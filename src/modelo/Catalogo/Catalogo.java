package modelo.Catalogo;

import Estructuras.ArbolGeneral;
import Estructuras.ListaEnlazada;
import Estructuras.NodoArbol;
import Estructuras.TablaHash;
import modelo.Enums.Especialidad;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;

public class Catalogo implements Serializable{

	private static final long serialVersionUID = 1L;

    public static final String ID_RAIZ = "CAT";

    private final ArbolGeneral<ElementoCatalogo> arbol;

    private transient TablaHash<String, NodoArbol<ElementoCatalogo>> indice;

    public Catalogo() {
        GrupoCatalogo raiz = new GrupoCatalogo(ID_RAIZ, "Catálogo de soporte");
        this.arbol = new ArbolGeneral<>(raiz);
        this.indice = new TablaHash<>();
        this.indice.insertar(raiz.getId(), arbol.getRaiz());
    }

    public GrupoCatalogo agregarGrupo(String idPadre, String id, String nombre) {
        GrupoCatalogo grupo = new GrupoCatalogo(id, nombre);
        agregar(idPadre, grupo);
        return grupo;
    }

    public TipoProblema agregarTipoProblema(String idGrupo, String id, String nombre, int complejidad, Especialidad especialidad) {
        TipoProblema tipo = new TipoProblema(id, nombre, complejidad, especialidad);
        agregar(idGrupo, tipo);
        return tipo;
    }

    public TipoServicio agregarTipoServicio(String idGrupo, String id, String nombre, boolean requiereAprobacion,
                                            int tiempoEntregaHoras, Especialidad especialidad) {
        TipoServicio tipo = new TipoServicio(id, nombre, requiereAprobacion, tiempoEntregaHoras, especialidad);
        agregar(idGrupo, tipo);
        return tipo;
    }

    private void agregar(String idPadre, ElementoCatalogo elemento) {
        NodoArbol<ElementoCatalogo> padre = nodo(idPadre);
        if (padre.getDato().esSeleccionable()) {
            throw new IllegalArgumentException("No se puede agregar nada dentro de \"" + padre.getDato().getNombre()
                    + "\": no es una categoría");
        }
        if (indice.contiene(elemento.getId())) {
            throw new IllegalArgumentException("Ya existe un elemento con el identificador: " + elemento.getId());
        }
        NodoArbol<ElementoCatalogo> nuevo = arbol.agregarHijo(padre, elemento);
        indice.insertar(elemento.getId(), nuevo);
    }

    public int eliminar(String id) {
        NodoArbol<ElementoCatalogo> nodo = (id == null) ? null : indice.obtener(id);
        if (nodo == null || nodo.esRaiz()) {
            return 0;
        }
        int antes = arbol.getTamanio();
        quitarDelIndice(nodo);
        arbol.eliminarSubarbol(nodo);
        return antes - arbol.getTamanio();
    }

    private void quitarDelIndice(NodoArbol<ElementoCatalogo> nodo) {
        indice.eliminar(nodo.getDato().getId());
        for (NodoArbol<ElementoCatalogo> hijo : nodo.getHijos()) {
            quitarDelIndice(hijo);
        }
    }

    public ElementoCatalogo getRaiz() {
        return arbol.getRaiz().getDato();
    }

    public int getCantidad() {
        return arbol.getTamanio();
    }

    public ElementoCatalogo obtener(String id) {
        NodoArbol<ElementoCatalogo> nodo = (id == null) ? null : indice.obtener(id);
        return (nodo == null) ? null : nodo.getDato();
    }

    public TipoProblema obtenerTipoProblema(String id) {
        ElementoCatalogo elemento = obtener(id);
        return (elemento instanceof TipoProblema) ? (TipoProblema) elemento : null;
    }

    public TipoServicio obtenerTipoServicio(String id) {
        ElementoCatalogo elemento = obtener(id);
        return (elemento instanceof TipoServicio) ? (TipoServicio) elemento : null;
    }

    public ListaEnlazada<ElementoCatalogo> listarHijos(String idGrupo) {
        ListaEnlazada<ElementoCatalogo> hijos = new ListaEnlazada<>();
        for (NodoArbol<ElementoCatalogo> hijo : nodo(idGrupo).getHijos()) {
            hijos.agregar(hijo.getDato());
        }
        return hijos;
    }

    public ListaEnlazada<TipoProblema> listarTiposProblema() {
        ListaEnlazada<TipoProblema> tipos = new ListaEnlazada<>();
        for (ElementoCatalogo elemento : arbol.recorridoPreorden()) {
            if (elemento instanceof TipoProblema) {
                tipos.agregar((TipoProblema) elemento);
            }
        }
        return tipos;
    }

    public ListaEnlazada<TipoServicio> listarTiposServicio() {
        ListaEnlazada<TipoServicio> tipos = new ListaEnlazada<>();
        for (ElementoCatalogo elemento : arbol.recorridoPreorden()) {
            if (elemento instanceof TipoServicio) {
                tipos.agregar((TipoServicio) elemento);
            }
        }
        return tipos;
    }

    public String obtenerRuta(String id) {
        StringBuilder ruta = new StringBuilder();
        boolean esLaRaiz = true;
        for (ElementoCatalogo elemento : arbol.obtenerCamino(nodo(id))) {
            if (esLaRaiz) {
                esLaRaiz = false;
                continue;
            }
            if (ruta.length() > 0) {
                ruta.append(" > ");
            }
            ruta.append(elemento.getNombre());
        }
        return ruta.toString();
    }

    private NodoArbol<ElementoCatalogo> nodo(String id) {
        NodoArbol<ElementoCatalogo> nodo = (id == null) ? null : indice.obtener(id);
        if (nodo == null) {
            throw new IllegalArgumentException("No existe el elemento del catálogo: " + id);
        }
        return nodo;
    }

    private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
        entrada.defaultReadObject();
        indice = new TablaHash<>();
        for (NodoArbol<ElementoCatalogo> nodo : arbol.buscarTodos(elemento -> elemento != null)) {
            indice.insertar(nodo.getDato().getId(), nodo);
        }
    }
	
}
