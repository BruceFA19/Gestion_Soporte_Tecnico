package modelo.Organizacion;

import Estructuras.Camino;
import Estructuras.Grafo;
import Estructuras.ListaEnlazada;
import Estructuras.ResultadoDijkstra;
import Estructuras.RutaVisita;
import java.io.Serializable;

public class RedAgencias implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Grafo<String> grafo = new Grafo<>(false);

    public boolean agregarAgencia(String idAgencia) {
        return grafo.agregarVertice(idAgencia, idAgencia);
    }

    public boolean existeAgencia(String idAgencia) {
        return grafo.contieneVertice(idAgencia);
    }

    public boolean eliminarAgencia(String idAgencia) {
        return grafo.eliminarVertice(idAgencia);
    }

    public void conectar(String idAgenciaA, String idAgenciaB, int minutos) {
        if (minutos < 1) {
            throw new IllegalArgumentException("El tiempo de traslado debe ser de al menos 1 minuto (recibido: " + minutos + ")");
        }
        grafo.agregarArista(idAgenciaA, idAgenciaB, minutos);
    }

    public boolean desconectar(String idAgenciaA, String idAgenciaB) {
        return grafo.eliminarArista(idAgenciaA, idAgenciaB);
    }

    public int getMinutosDirectos(String idAgenciaA, String idAgenciaB) {
        return grafo.getPeso(idAgenciaA, idAgenciaB);
    }

    public ResultadoDijkstra calcularDesde(String idAgencia) {
        return grafo.distanciasDesde(idAgencia);
    }

    public long minutosHasta(ResultadoDijkstra tabla, String idAgencia) {
        if (tabla == null || !existeAgencia(idAgencia) || !tabla.alcanza(idAgencia)) {
            return -1;
        }
        return tabla.getDistancia(idAgencia);
    }

    public long minutosEntre(String idAgenciaA, String idAgenciaB) {
        Camino camino = grafo.caminoMasCorto(idAgenciaA, idAgenciaB);
        return (camino == null) ? -1 : camino.getDistanciaTotal();
    }

    public Camino rutaMasCorta(String idAgenciaA, String idAgenciaB) {
        return grafo.caminoMasCorto(idAgenciaA, idAgenciaB);
    }

    public RutaVisita planificarVisitas(String idAgenciaInicio, ListaEnlazada<String> idsPorVisitar) {
        return grafo.rutaVecinoMasCercano(idAgenciaInicio, idsPorVisitar);
    }

    public int getCantidadAgencias() {
        return grafo.getCantidadVertices();
    }

    public int getCantidadConexiones() {
        return grafo.getCantidadAristas();
    }

    public ListaEnlazada<String> listarAgencias() {
        return grafo.obtenerIds();
    }

}
