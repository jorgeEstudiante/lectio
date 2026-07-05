package duoc.cl.lector.model;

import java.util.List;

public class Capitulo {
    private String titulo;
    private int indiceInicioOracion;
    private int indiceFinOracion;
    private List<String> subTitulos;

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public int getIndiceInicioOracion() { return indiceInicioOracion; }
    public void setIndiceInicioOracion(int indiceInicioOracion) { this.indiceInicioOracion = indiceInicioOracion; }
    public int getIndiceFinOracion() { return indiceFinOracion; }
    public void setIndiceFinOracion(int indiceFinOracion) { this.indiceFinOracion = indiceFinOracion; }
    public List<String> getSubTitulos() { return subTitulos; }
    public void setSubTitulos(List<String> subTitulos) { this.subTitulos = subTitulos; }
}
