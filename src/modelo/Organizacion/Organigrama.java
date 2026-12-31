package modelo.Organizacion;

import Estructuras.ArbolGeneral;
import Estructuras.ListaEnlazada;
import Estructuras.NodoArbol;
import Estructuras.TablaHash;
import modelo.Enums.TipoUnidad;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.function.ToIntFunction;

public class Organigrama implements Serializable {

	private static final long serialVersionUID = 1L;

    private final ArbolGeneral<UnidadOrganizativa> arbol;

    private transient TablaHash<String, NodoArbol<UnidadOrganizativa>> indice;

    public Organigrama(String idBanco, String nombreBanco) {
        UnidadOrganizativa raiz = new UnidadOrganizativa(idBanco, nombreBanco, TipoUnidad.BANCO, 0);
        this.arbol = new ArbolGeneral<>(raiz);
        this.indice = new TablaHash<>();
        this.indice.insertar(raiz.getId(), arbol.getRaiz());
    }

    public UnidadOrganizativa agregarUnidad(String idPadre, String id, String nombre, TipoUnidad tipo, int criticidad) {
        NodoArbol<UnidadOrganizativa> nodoPadre = nodo(idPadre);
        if (id != null && indice.contiene(id)) {
            throw new IllegalArgumentException("Ya existe una unidad con el identificador: " + id);
        }
        UnidadOrganizativa nueva = new UnidadOrganizativa(id, nombre, tipo, criticidad);
        UnidadOrganizativa padre = nodoPadre.getDato();
        if (!padre.getTipo().puedeContener(tipo)) {
            throw new IllegalArgumentException("Un(a) " + tipo.getEtiqueta().toLowerCase() + " no puede estar dentro de un(a) "
                    + padre.getTipo().getEtiqueta().toLowerCase());
        }
        NodoArbol<UnidadOrganizativa> nodoNuevo = arbol.agregarHijo(nodoPadre, nueva);
        indice.insertar(id, nodoNuevo);
        return nueva;
    }

    public UnidadOrganizativa agregarZona(String idBanco, String id, String nombre) {
        return agregarUnidad(idBanco, id, nombre, TipoUnidad.ZONA, 0);
    }

    public UnidadOrganizativa agregarAgencia(String idZona, String id, String nombre) {
        return agregarUnidad(idZona, id, nombre, TipoUnidad.AGENCIA, 0);
    }

    public UnidadOrganizativa agregarDepartamento(String idAgencia, String id, String nombre, int criticidad) {
        return agregarUnidad(idAgencia, id, nombre, TipoUnidad.DEPARTAMENTO, criticidad);
    }

    public int eliminarUnidad(String id) {
        NodoArbol<UnidadOrganizativa> nodo = (id == null) ? null : indice.obtener(id);
        if (nodo == null || nodo.esRaiz()) {
            return 0;
        }
        int antes = arbol.getTamanio();
        quitarDelIndice(nodo);
        arbol.eliminarSubarbol(nodo);
        return antes - arbol.getTamanio();
    }

    private void quitarDelIndice(NodoArbol<UnidadOrganizativa> nodo) {
        indice.eliminar(nodo.getDato().getId());
        for (NodoArbol<UnidadOrganizativa> hijo : nodo.getHijos()) {
            quitarDelIndice(hijo);
        }
    }

    public boolean moverUnidad(String id, String idNuevoPadre) {
        NodoArbol<UnidadOrganizativa> nodo = nodo(id);
        NodoArbol<UnidadOrganizativa> nuevoPadre = nodo(idNuevoPadre);
        if (!nuevoPadre.getDato().getTipo().puedeContener(nodo.getDato().getTipo())) {
            return false;
        }
        return arbol.moverSubarbol(nodo, nuevoPadre);
    }

    public UnidadOrganizativa getRaiz() {
        return arbol.getRaiz().getDato();
    }

    public int getCantidad() {
        return arbol.getTamanio();
    }

    public boolean existe(String id) {
        return id != null && indice.contiene(id);
    }

    public UnidadOrganizativa obtenerUnidad(String id) {
        NodoArbol<UnidadOrganizativa> nodo = (id == null) ? null : indice.obtener(id);
        return (nodo == null) ? null : nodo.getDato();
    }

    public ListaEnlazada<UnidadOrganizativa> listarHijos(String idPadre) {
        ListaEnlazada<UnidadOrganizativa> hijos = new ListaEnlazada<>();
        for (NodoArbol<UnidadOrganizativa> hijo : nodo(idPadre).getHijos()) {
            hijos.agregar(hijo.getDato());
        }
        return hijos;
    }

    public ListaEnlazada<UnidadOrganizativa> listarPorTipo(TipoUnidad tipo) {
        ListaEnlazada<UnidadOrganizativa> resultado = new ListaEnlazada<>();
        for (UnidadOrganizativa unidad : arbol.recorridoPreorden()) {
            if (unidad.getTipo() == tipo) {
                resultado.agregar(unidad);
            }
        }
        return resultado;
    }

    public ListaEnlazada<UnidadOrganizativa> recorridoPreorden() {
        return arbol.recorridoPreorden();
    }

    public int obtenerNivel(String id) {
        return arbol.obtenerNivel(nodo(id));
    }

    public String obtenerRuta(String id) {
        StringBuilder ruta = new StringBuilder();
        for (UnidadOrganizativa unidad : arbol.obtenerCamino(nodo(id))) {
            if (ruta.length() > 0) {
                ruta.append(" > ");
            }
            ruta.append(unidad.getNombre());
        }
        return ruta.toString();
    }

    public UnidadOrganizativa obtenerAgencia(String idUnidad) {
        for (NodoArbol<UnidadOrganizativa> actual = nodo(idUnidad); actual != null; actual = actual.getPadre()) {
            if (actual.getDato().getTipo() == TipoUnidad.AGENCIA) {
                return actual.getDato();
            }
        }
        return null;
    }

    public int obtenerCriticidad(String idDepartamento) {
        UnidadOrganizativa unidad = nodo(idDepartamento).getDato();
        if (unidad.getTipo() != TipoUnidad.DEPARTAMENTO) {
            throw new IllegalArgumentException("Solo los departamentos tienen criticidad: " + idDepartamento);
        }
        return unidad.getCriticidad();
    }

    public int sumarSubarbol(String idUnidad, ToIntFunction<UnidadOrganizativa> valor) {
        return arbol.sumarSubarbol(nodo(idUnidad), valor);
    }

    private NodoArbol<UnidadOrganizativa> nodo(String id) {
        NodoArbol<UnidadOrganizativa> nodo = (id == null) ? null : indice.obtener(id);
        if (nodo == null) {
            throw new IllegalArgumentException("No existe la unidad: " + id);
        }
        return nodo;
    }

    private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
        entrada.defaultReadObject();
        indice = new TablaHash<>();
        for (NodoArbol<UnidadOrganizativa> nodo : arbol.buscarTodos(unidad -> unidad != null)) {
            indice.insertar(nodo.getDato().getId(), nodo);
        }
    }
	
}
