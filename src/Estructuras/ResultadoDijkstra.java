package Estructuras;

public class ResultadoDijkstra {

	public static final long INFINITO = Long.MAX_VALUE;

    private final String origenId;
    private final String[] ids;
    private final long[] distancia;
    private final int[] predecesor;
    private TablaHash<String, Integer> indicePorId;

    ResultadoDijkstra(String origenId, String[] ids, long[] distancia, int[] predecesor) {
        this.origenId = origenId;
        this.ids = ids;
        this.distancia = distancia;
        this.predecesor = predecesor;
    }

    public String getOrigen() {
        return origenId;
    }

    public boolean alcanza(String id) {
        return distancia[indiceDe(id)] != INFINITO;
    }

    public long getDistancia(String id) {
        return distancia[indiceDe(id)];
    }

    public Camino getCamino(String id) {
        int destino = indiceDe(id);
        if (distancia[destino] == INFINITO) {
            return null;
        }
        ListaEnlazada<String> vertices = new ListaEnlazada<>();
        for (int actual = destino; actual != -1; actual = predecesor[actual]) {
            vertices.agregarAlInicio(ids[actual]);
        }
        return new Camino(vertices, distancia[destino]);
    }

    private int indiceDe(String id) {
        if (indicePorId == null) {
            indicePorId = new TablaHash<>();
            for (int i = 0; i < ids.length; i++) {
                indicePorId.insertar(ids[i], i);
            }
        }
        Integer indice = (id == null) ? null : indicePorId.obtener(id);
        if (indice == null) {
            throw new IllegalArgumentException("No existe el vértice: " + id);
        }
        return indice;
    }
	
}
