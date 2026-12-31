package modelo.Organizacion;

import Estructuras.Direccion;
import Estructuras.Grafo;
import Estructuras.ListaEnlazada;
import modelo.Enums.TipoEquipo;
import java.io.Serializable;

public class Infraestructura implements Serializable{

	private static final long serialVersionUID = 1L;

    private final Grafo<Equipo> grafo = new Grafo<>(true);

    public boolean agregarEquipo(Equipo equipo) {
        if (equipo == null) {
            throw new IllegalArgumentException("El equipo no puede ser nulo");
        }
        return grafo.agregarVertice(equipo.getId(), equipo);
    }

    public boolean conectar(String idAlimenta, String idAlimentado) {
        return grafo.agregarAristaSinCiclo(idAlimenta, idAlimentado);
    }

    public boolean desconectar(String idAlimenta, String idAlimentado) {
        return grafo.eliminarArista(idAlimenta, idAlimentado);
    }

    public boolean eliminarEquipo(String id) {
        return grafo.eliminarVertice(id);
    }

    public boolean existeEquipo(String id) {
        return grafo.contieneVertice(id);
    }

    public Equipo obtenerEquipo(String id) {
        return grafo.contieneVertice(id) ? grafo.obtenerDato(id) : null;
    }

    public int getCantidadEquipos() {
        return grafo.getCantidadVertices();
    }

    public ListaEnlazada<Equipo> listarEquipos() {
        return grafo.obtenerDatos();
    }

    public ListaEnlazada<Equipo> listarEquiposDeAgencia(String idAgencia) {
        ListaEnlazada<Equipo> resultado = new ListaEnlazada<>();
        for (Equipo equipo : grafo.obtenerDatos()) {
            if (equipo.getIdAgencia().equals(idAgencia)) {
                resultado.agregar(equipo);
            }
        }
        return resultado;
    }

    public ImpactoFalla analizarFalla(String idEquipo) {
        Equipo origen = grafo.obtenerDato(idEquipo);
        ListaEnlazada<Equipo> afectados = new ListaEnlazada<>();
        ListaEnlazada<String> agencias = new ListaEnlazada<>();
        agencias.agregar(origen.getIdAgencia());

        boolean primero = true;
        for (String id : grafo.recorridoAnchura(idEquipo, Direccion.SALIENTE)) {
            if (primero) {
                primero = false;
                continue;
            }
            Equipo afectado = grafo.obtenerDato(id);
            afectados.agregar(afectado);
            if (!agencias.contiene(afectado.getIdAgencia())) {
                agencias.agregar(afectado.getIdAgencia());
            }
        }

        int alcance;
        if (origen.getTipo().esCentral() || agencias.getTamanio() >= 2) {
            alcance = ImpactoFalla.ALCANCE_AMPLIO;
        } else if (!afectados.estaVacia()) {
            alcance = ImpactoFalla.ALCANCE_MEDIO;
        } else {
            alcance = ImpactoFalla.ALCANCE_PUNTUAL;
        }
        return new ImpactoFalla(origen, afectados, agencias, alcance);
    }

    public ListaEnlazada<Equipo> listarDependencias(String idEquipo) {
        ListaEnlazada<Equipo> dependencias = new ListaEnlazada<>();
        boolean primero = true;
        for (String id : grafo.recorridoAnchura(idEquipo, Direccion.ENTRANTE)) {
            if (primero) {
                primero = false;
                continue;
            }
            dependencias.agregar(grafo.obtenerDato(id));
        }
        return dependencias;
    }

    public ListaEnlazada<Equipo> causasProbables(ListaEnlazada<String> idsEquiposConFalla) {
        ListaEnlazada<Equipo> causas = new ListaEnlazada<>();
        for (String id : grafo.origenesComunes(idsEquiposConFalla)) {
            causas.agregar(grafo.obtenerDato(id));
        }
        return causas;
    }

    public int contarPorTipo(TipoEquipo tipo) {
        int total = 0;
        for (Equipo equipo : grafo.obtenerDatos()) {
            if (equipo.getTipo() == tipo) {
                total++;
            }
        }
        return total;
    }
	
}
