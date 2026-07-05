package duoc.cl.lector.service;

import duoc.cl.lector.model.Capitulo;
import duoc.cl.lector.model.Libro;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.*;
import java.text.BreakIterator;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class ProcesadorLibroService {

    public Libro procesar(MultipartFile archivo) throws IOException {
        String nombre = archivo.getOriginalFilename();
        if (nombre == null) return null;
        String ext = nombre.toLowerCase();

        if (ext.endsWith(".epub")) {
            return procesarEpub(archivo);
        } else if (ext.endsWith(".pdf")) {
            return procesarPdf(archivo);
        }
        throw new IllegalArgumentException("Formato no soportado: " + ext);
    }

    private Libro procesarEpub(MultipartFile archivo) throws IOException {
        Libro libro = new Libro();
        libro.setTamanoBytes(archivo.getSize());

        Map<String, byte[]> zipEntries = new LinkedHashMap<>();
        try (ZipInputStream zis = new ZipInputStream(archivo.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = zis.read(buf)) != -1) {
                        baos.write(buf, 0, len);
                    }
                    zipEntries.put(entry.getName(), baos.toByteArray());
                }
                zis.closeEntry();
            }
        }

        String opfPath = findOpfPath(zipEntries);
        if (opfPath == null) {
            libro.setTitulo("EPUB sin metadatos");
            libro.setAutor("Anónimo");
        } else {
            parseOpf(opfPath, zipEntries, libro);
        }

        String baseDir = opfPath != null ? opfPath.substring(0, opfPath.lastIndexOf('/') + 1) : "";
        List<String> contentPaths = findContentPaths(opfPath, zipEntries);
        if (contentPaths.isEmpty()) {
            for (String name : zipEntries.keySet()) {
                if (name.matches(".*\\.(xhtml|html|htm|xml)$") && !name.contains("toc.ncx")
                        && !name.endsWith(".opf") && !name.contains("META-INF")) {
                    contentPaths.add(name);
                }
            }
        }

        StringBuilder textCompleto = new StringBuilder();
        List<Capitulo> capitulos = new ArrayList<>();
        int idx = 0;

        for (String path : contentPaths) {
            byte[] data = zipEntries.get(path);
            if (data == null) continue;
            String html = new String(data, "UTF-8");
            String text = extraerTextoHtml(html);
            if (text.isBlank()) continue;

            String tituloCap = extraerTituloHtml(html, path);
            Capitulo cap = new Capitulo();
            cap.setTitulo(tituloCap != null ? tituloCap : "Capítulo " + (capitulos.size() + 1));
            cap.setIndiceInicioOracion(idx);

            String[] oraciones = dividirEnOraciones(text);
            for (String or : oraciones) {
                textCompleto.append(or).append("\n");
                idx++;
            }
            cap.setIndiceFinOracion(idx);
            capitulos.add(cap);
        }

        libro.setCapitulos(capitulos.isEmpty() ? null : capitulos);
        String finalText = textCompleto.toString();
        libro.setOraciones(Arrays.asList(dividirEnOraciones(finalText)));
        libro.setTotalPaginas(capitulos.size());
        return libro;
    }

    private String findOpfPath(Map<String, byte[]> entries) {
        byte[] containerData = entries.get("META-INF/container.xml");
        if (containerData != null) {
            try {
                DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
                var doc = db.parse(new ByteArrayInputStream(containerData));
                var nodes = doc.getElementsByTagName("rootfile");
                if (nodes.getLength() > 0) {
                    return nodes.item(0).getAttributes().getNamedItem("full-path").getTextContent();
                }
            } catch (Exception ignored) {}
        }
        for (String name : entries.keySet()) {
            if (name.endsWith(".opf")) return name;
        }
        return null;
    }

    private void parseOpf(String opfPath, Map<String, byte[]> entries, Libro libro) {
        try {
            byte[] data = entries.get(opfPath);
            if (data == null) return;
            DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            var doc = db.parse(new ByteArrayInputStream(data));
            doc.getDocumentElement().normalize();

            var metadata = doc.getElementsByTagNameNS("*", "metadata");
            if (metadata.getLength() > 0) {
                var meta = metadata.item(0);
                var titles = meta.getChildNodes();
                for (int i = 0; i < titles.getLength(); i++) {
                    var node = titles.item(i);
                    if ("title".equals(node.getLocalName())) {
                        libro.setTitulo(node.getTextContent().trim());
                        break;
                    }
                }
                for (int i = 0; i < titles.getLength(); i++) {
                    var node = titles.item(i);
                    if ("creator".equals(node.getLocalName())) {
                        libro.setAutor(node.getTextContent().trim());
                        break;
                    }
                }
            }
            if (libro.getTitulo() == null) libro.setTitulo("EPUB sin título");
            if (libro.getAutor() == null) libro.setAutor("Anónimo");
        } catch (Exception ignored) {
            libro.setTitulo("EPUB sin título");
            libro.setAutor("Anónimo");
        }
    }

    private List<String> findContentPaths(String opfPath, Map<String, byte[]> entries) {
        List<String> paths = new ArrayList<>();
        if (opfPath == null) return paths;
        try {
            byte[] data = entries.get(opfPath);
            if (data == null) return paths;
            DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            var doc = db.parse(new ByteArrayInputStream(data));
            doc.getDocumentElement().normalize();

            var spine = doc.getElementsByTagNameNS("*", "spine");
            if (spine.getLength() == 0) return paths;

            var itemrefs = spine.item(0).getChildNodes();
            var manifest = doc.getElementsByTagNameNS("*", "manifest");
            if (manifest.getLength() == 0) return paths;

            Map<String, String> idToHref = new HashMap<>();
            var items = manifest.item(0).getChildNodes();
            for (int i = 0; i < items.getLength(); i++) {
                var item = items.item(i);
                if ("item".equals(item.getLocalName())) {
                    String id = item.getAttributes().getNamedItem("id").getTextContent();
                    String href = item.getAttributes().getNamedItem("href").getTextContent();
                    idToHref.put(id, href);
                }
            }

            String baseDir = opfPath.contains("/") ? opfPath.substring(0, opfPath.lastIndexOf('/') + 1) : "";
            for (int i = 0; i < itemrefs.getLength(); i++) {
                var ref = itemrefs.item(i);
                if ("itemref".equals(ref.getLocalName())) {
                    String idref = ref.getAttributes().getNamedItem("idref").getTextContent();
                    String href = idToHref.get(idref);
                    if (href != null) {
                        String fullPath = baseDir + href;
                        if (entries.containsKey(fullPath)) {
                            paths.add(fullPath);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        return paths;
    }

    private String extraerTituloHtml(String html, String path) {
        try {
            String clean = html.replaceAll("(?s)<!--.*?-->", "");
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(
                "<title[^>]*>([^<]+)</title>", java.util.regex.Pattern.CASE_INSENSITIVE);
            var m = p.matcher(clean);
            if (m.find()) {
                String t = m.group(1).trim();
                if (!t.isEmpty()) return t;
            }
            p = java.util.regex.Pattern.compile(
                "<h1[^>]*>([^<]+)</h1>", java.util.regex.Pattern.CASE_INSENSITIVE);
            m = p.matcher(clean);
            if (m.find()) {
                String t = m.group(1).trim();
                if (!t.isEmpty()) return t;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private Libro procesarPdf(MultipartFile archivo) throws IOException {
        Libro libro = new Libro();
        libro.setTamanoBytes(archivo.getSize());

        try (InputStream is = archivo.getInputStream(); PDDocument doc = Loader.loadPDF(is.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(doc);
            libro.setTitulo(extraerTituloPdf(text));
            libro.setAutor("Desconocido");

            String[] lineas = text.split("\n");
            List<Capitulo> capitulos = new ArrayList<>();
            StringBuilder textCompleto = new StringBuilder();
            int idx = 0;
            Capitulo capActual = new Capitulo();
            capActual.setTitulo("Inicio");
            capActual.setIndiceInicioOracion(0);
            StringBuilder capText = new StringBuilder();

            for (String linea : lineas) {
                String trimmed = linea.trim();
                if (trimmed.isEmpty()) continue;
                if (esTituloCapitulo(trimmed)) {
                    String[] orsCap = dividirEnOraciones(capText.toString());
                    capActual.setIndiceFinOracion(idx + orsCap.length);
                    capitulos.add(capActual);

                    capActual = new Capitulo();
                    capActual.setTitulo(trimmed);
                    capActual.setIndiceInicioOracion(idx + orsCap.length);
                    idx += orsCap.length;
                    capText = new StringBuilder();
                } else {
                    capText.append(trimmed).append(" ");
                    textCompleto.append(trimmed).append(" ");
                }
            }

            String[] ultimas = dividirEnOraciones(capText.toString());
            capActual.setIndiceFinOracion(idx + ultimas.length);
            capitulos.add(capActual);

            libro.setCapitulos(capitulos);
            libro.setOraciones(Arrays.asList(dividirEnOraciones(textCompleto.toString())));
            libro.setTotalPaginas(doc.getNumberOfPages());
        }
        return libro;
    }

    private String extraerTextoHtml(String html) {
        return html.replaceAll("(?s)<style[^>]*>.*?</style>", " ")
                   .replaceAll("(?s)<script[^>]*>.*?</script>", " ")
                   .replaceAll("<[^>]+>", " ")
                   .replaceAll("&[^;]+;", " ")
                   .replaceAll("\\s+", " ")
                   .trim();
    }

    private String[] dividirEnOraciones(String text) {
        if (text == null || text.isBlank()) return new String[0];
        List<String> oraciones = new ArrayList<>();
        BreakIterator bi = BreakIterator.getSentenceInstance(new Locale("es", "ES"));
        bi.setText(text);
        int start = bi.first();
        for (int end = bi.next(); end != BreakIterator.DONE; start = end, end = bi.next()) {
            String oracion = text.substring(start, end).trim();
            if (!oracion.isEmpty()) {
                oraciones.add(oracion);
            }
        }
        if (oraciones.isEmpty()) {
            oraciones.add(text.trim());
        }
        return oraciones.toArray(new String[0]);
    }

    private boolean esTituloCapitulo(String linea) {
        String l = linea.toUpperCase().trim();
        return l.matches("^(CAP[ÍI]TULO|CHAPTER|SECTION|UNIT|PART|LECCI[ÓO]N)\\s+.*")
            || l.matches("^[IVXLCDM]+\\.\\s+.*")
            || l.matches("^\\d+\\.\\s+[A-Z].*")
            || (l.length() > 3 && l.length() < 100 && !l.contains(".") && !l.endsWith("?") && !l.endsWith("!"));
    }

    private String extraerTituloPdf(String text) {
        String[] lines = text.split("\n");
        for (String line : lines) {
            String t = line.trim();
            if (t.length() > 5 && t.length() < 200) return t;
        }
        return "Documento PDF";
    }
}
