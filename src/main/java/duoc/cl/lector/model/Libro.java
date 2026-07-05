package duoc.cl.lector.model;

import java.util.List;

public class Libro {
    private String titulo;
    private String autor;
    private List<Capitulo> capitulos;
    private List<String> oraciones;
    private long tamanoBytes;
    private int totalPaginas;

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }
    public List<Capitulo> getCapitulos() { return capitulos; }
    public void setCapitulos(List<Capitulo> capitulos) { this.capitulos = capitulos; }
    public List<String> getOraciones() { return oraciones; }
    public void setOraciones(List<String> oraciones) { this.oraciones = oraciones; }
    public long getTamanoBytes() { return tamanoBytes; }
    public void setTamanoBytes(long tamanoBytes) { this.tamanoBytes = tamanoBytes; }
    public int getTotalPaginas() { return totalPaginas; }
    public void setTotalPaginas(int totalPaginas) { this.totalPaginas = totalPaginas; }
}
