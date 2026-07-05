package duoc.cl.lector.service;

import duoc.cl.lector.model.Capitulo;
import duoc.cl.lector.model.Libro;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;

import java.util.*;
import java.util.stream.Collectors;

@Service
@SessionScope
public class SesionLecturaService {

    private Libro libro;
    private int indiceActual;
    private List<Integer> resultadosBusqueda;
    private int indiceBusquedaActual;

    public void cargarLibro(Libro libro) {
        this.libro = libro;
        this.indiceActual = 0;
        this.resultadosBusqueda = null;
        this.indiceBusquedaActual = -1;
    }

    public Libro getLibro() { return libro; }
    public int getIndiceActual() { return indiceActual; }
    public int getTotalOraciones() { return libro != null ? libro.getOraciones().size() : 0; }

    public String getOracionActual() {
        if (libro == null || libro.getOraciones().isEmpty()) return "";
        if (indiceActual < 0) indiceActual = 0;
        if (indiceActual >= libro.getOraciones().size()) indiceActual = libro.getOraciones().size() - 1;
        return libro.getOraciones().get(indiceActual);
    }

    public boolean hayAnterior() { return indiceActual > 0; }
    public boolean haySiguiente() { return libro != null && indiceActual < libro.getOraciones().size() - 1; }

    public void anterior() {
        if (hayAnterior()) indiceActual--;
    }

    public void siguiente() {
        if (haySiguiente()) indiceActual++;
    }

    public void irAOracion(int index) {
        if (libro != null && index >= 0 && index < libro.getOraciones().size()) {
            indiceActual = index;
        }
    }

    public void irAOracionAleatoria() {
        if (libro == null || libro.getOraciones().isEmpty()) return;
        Random rand = new Random();
        indiceActual = rand.nextInt(libro.getOraciones().size());
    }

    public Map<String, Object> getEstado() {
        Map<String, Object> estado = new LinkedHashMap<>();
        estado.put("oracionActual", getOracionActual());
        estado.put("indiceActual", indiceActual);
        estado.put("totalOraciones", getTotalOraciones());
        estado.put("hayAnterior", hayAnterior());
        estado.put("haySiguiente", haySiguiente());
        if (libro != null) {
            estado.put("titulo", libro.getTitulo());
            estado.put("autor", libro.getAutor());
            estado.put("capitulos", libro.getCapitulos());
            estado.put("capituloActual", getCapituloActual());
        }
        if (resultadosBusqueda != null && !resultadosBusqueda.isEmpty() && indiceBusquedaActual >= 0
                && indiceBusquedaActual < resultadosBusqueda.size()) {
            estado.put("resultadoBusquedaIdx", indiceBusquedaActual + 1);
            estado.put("totalResultados", resultadosBusqueda.size());
        }
        estado.put("progreso", getProgreso());
        return estado;
    }

    public Capitulo getCapituloActual() {
        if (libro == null || libro.getCapitulos() == null) return null;
        for (Capitulo cap : libro.getCapitulos()) {
            if (indiceActual >= cap.getIndiceInicioOracion() && indiceActual < cap.getIndiceFinOracion()) {
                return cap;
            }
        }
        return libro.getCapitulos().isEmpty() ? null : libro.getCapitulos().getLast();
    }

    public void irACapitulo(int indiceCapitulo) {
        if (libro == null || libro.getCapitulos() == null) return;
        if (indiceCapitulo >= 0 && indiceCapitulo < libro.getCapitulos().size()) {
            indiceActual = libro.getCapitulos().get(indiceCapitulo).getIndiceInicioOracion();
        }
    }

    public List<Integer> buscar(String query) {
        if (libro == null || query == null || query.isBlank()) {
            resultadosBusqueda = null;
            indiceBusquedaActual = -1;
            return Collections.emptyList();
        }
        String q = query.toLowerCase();
        resultadosBusqueda = new ArrayList<>();
        for (int i = 0; i < libro.getOraciones().size(); i++) {
            if (libro.getOraciones().get(i).toLowerCase().contains(q)) {
                resultadosBusqueda.add(i);
            }
        }
        indiceBusquedaActual = 0;
        return resultadosBusqueda;
    }

    public boolean irAResultadoBusqueda(int idxResultado) {
        if (resultadosBusqueda == null || resultadosBusqueda.isEmpty()) return false;
        if (idxResultado < 0) idxResultado = 0;
        if (idxResultado >= resultadosBusqueda.size()) idxResultado = resultadosBusqueda.size() - 1;
        indiceBusquedaActual = idxResultado;
        indiceActual = resultadosBusqueda.get(indiceBusquedaActual);
        return true;
    }

    public int getProgreso() {
        if (libro == null || libro.getOraciones().isEmpty()) return 0;
        return (indiceActual * 100) / libro.getOraciones().size();
    }

    public void limpiar() {
        libro = null;
        indiceActual = 0;
        resultadosBusqueda = null;
        indiceBusquedaActual = -1;
    }
}
