package Estructuras;

import java.io.Serializable;

public class Camino implements Serializable {

	private static final long serialVersionUID = 1L;

    private final ListaEnlazada<String> vertices;
    private final long distanciaTotal;

    public Camino(ListaEnlazada<String> vertices, long distanciaTotal) {
        this.vertices = vertices;
        this.distanciaTotal = distanciaTotal;
    }

    public ListaEnlazada<String> getVertices() {
        return vertices;
    }

    public long getDistanciaTotal() {
        return distanciaTotal;
    }

    public String getOrigen() {
        return vertices.obtenerPrimero();
    }

    public String getDestino() {
        return vertices.obtenerUltimo();
    }

    public int getCantidadTramos() {
        return vertices.getTamanio() - 1;
    }

    @Override
    public String toString() {
        StringBuilder texto = new StringBuilder();
        for (String id : vertices) {
            if (texto.length() > 0) {
                texto.append(" > ");
            }
            texto.append(id);
        }
        return texto + " (" + distanciaTotal + ")";
    }
	
}
