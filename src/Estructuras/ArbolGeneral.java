package Estructuras;

import java.io.Serializable;
import java.util.Comparator;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public class ArbolGeneral<T> implements Serializable {

	private static final long serialVersionUID = 1L;

    private final NodoArbol<T> raiz;
    private int tamanio;

    public ArbolGeneral(T datoRaiz) {
        if (datoRaiz == null) {
            throw new IllegalArgumentException("El dato de la raíz no puede ser nulo");
        }
        this.raiz = new NodoArbol<>(datoRaiz, null);
        this.tamanio = 1;
    }

    public NodoArbol<T> getRaiz() {
        return raiz;
    }

    public int getTamanio() {
        return tamanio;
    }

    public NodoArbol<T> agregarHijo(NodoArbol<T> padre, T dato) {
        if (dato == null) {
            throw new IllegalArgumentException("El dato no puede ser nulo");
        }
        validarPertenencia(padre);
        NodoArbol<T> nuevo = new NodoArbol<>(dato, padre);
        padre.hijos.agregar(nuevo);
        tamanio++;
        return nuevo;
    }

    public boolean eliminarSubarbol(NodoArbol<T> nodo) {
        if (nodo == null || nodo == raiz || !perteneceAlArbol(nodo)) {
            return false;
        }
        nodo.padre.hijos.eliminarDato(nodo);
        tamanio -= contarNodos(nodo);
        nodo.padre = null;
        return true;
    }

    public boolean moverSubarbol(NodoArbol<T> nodo, NodoArbol<T> nuevoPadre) {
        if (nodo == null || nuevoPadre == null || nodo == raiz) {
            return false;
        }
        if (!perteneceAlArbol(nodo) || !perteneceAlArbol(nuevoPadre)) {
            return false;
        }
        if (nuevoPadre == nodo || esAncestro(nodo, nuevoPadre)) {
            return false;
        }
        nodo.padre.hijos.eliminarDato(nodo);
        nodo.padre = nuevoPadre;
        nuevoPadre.hijos.agregar(nodo);
        return true;
    }

    public void ordenarHijos(NodoArbol<T> padre, Comparator<? super T> comparador) {
        validarPertenencia(padre);
        padre.hijos.ordenar((a, b) -> comparador.compare(a.getDato(), b.getDato()));
    }

    public boolean perteneceAlArbol(NodoArbol<T> nodo) {
        NodoArbol<T> actual = nodo;
        while (actual != null) {
            if (actual == raiz) {
                return true;
            }
            actual = actual.padre;
        }
        return false;
    }

    public boolean esAncestro(NodoArbol<T> posibleAncestro, NodoArbol<T> nodo) {
        NodoArbol<T> actual = (nodo == null) ? null : nodo.padre;
        while (actual != null) {
            if (actual == posibleAncestro) {
                return true;
            }
            actual = actual.padre;
        }
        return false;
    }

    private void validarPertenencia(NodoArbol<T> nodo) {
        if (nodo == null || !perteneceAlArbol(nodo)) {
            throw new IllegalArgumentException("El nodo no pertenece a este árbol");
        }
    }

    public NodoArbol<T> buscar(Predicate<? super T> condicion) {
        return buscar(raiz, condicion);
    }

    private NodoArbol<T> buscar(NodoArbol<T> nodo, Predicate<? super T> condicion) {
        if (condicion.test(nodo.getDato())) {
            return nodo;
        }
        for (NodoArbol<T> hijo : nodo.hijos) {
            NodoArbol<T> encontrado = buscar(hijo, condicion);
            if (encontrado != null) {
                return encontrado;
            }
        }
        return null;
    }

    public ListaEnlazada<NodoArbol<T>> buscarTodos(Predicate<? super T> condicion) {
        ListaEnlazada<NodoArbol<T>> resultado = new ListaEnlazada<>();
        buscarTodos(raiz, condicion, resultado);
        return resultado;
    }

    private void buscarTodos(NodoArbol<T> nodo, Predicate<? super T> condicion, ListaEnlazada<NodoArbol<T>> resultado) {
        if (condicion.test(nodo.getDato())) {
            resultado.agregar(nodo);
        }
        for (NodoArbol<T> hijo : nodo.hijos) {
            buscarTodos(hijo, condicion, resultado);
        }
    }

    public int obtenerNivel(NodoArbol<T> nodo) {
        if (!perteneceAlArbol(nodo)) {
            return -1;
        }
        int nivel = 0;
        for (NodoArbol<T> actual = nodo.padre; actual != null; actual = actual.padre) {
            nivel++;
        }
        return nivel;
    }

    public ListaEnlazada<T> obtenerCamino(NodoArbol<T> nodo) {
        ListaEnlazada<T> camino = new ListaEnlazada<>();
        if (!perteneceAlArbol(nodo)) {
            return camino;
        }
        for (NodoArbol<T> actual = nodo; actual != null; actual = actual.padre) {
            camino.agregarAlInicio(actual.getDato());
        }
        return camino;
    }

    public int altura() {
        return altura(raiz);
    }

    private int altura(NodoArbol<T> nodo) {
        int mayor = 0;
        for (NodoArbol<T> hijo : nodo.hijos) {
            mayor = Math.max(mayor, altura(hijo));
        }
        return 1 + mayor;
    }

    public int contarHojas() {
        return contarHojas(raiz);
    }

    private int contarHojas(NodoArbol<T> nodo) {
        if (nodo.esHoja()) {
            return 1;
        }
        int total = 0;
        for (NodoArbol<T> hijo : nodo.hijos) {
            total += contarHojas(hijo);
        }
        return total;
    }

    private int contarNodos(NodoArbol<T> nodo) {
        int total = 1;
        for (NodoArbol<T> hijo : nodo.hijos) {
            total += contarNodos(hijo);
        }
        return total;
    }

    public ListaEnlazada<T> recorridoPreorden() {
        ListaEnlazada<T> lista = new ListaEnlazada<>();
        preorden(raiz, lista);
        return lista;
    }

    private void preorden(NodoArbol<T> nodo, ListaEnlazada<T> lista) {
        lista.agregar(nodo.getDato());
        for (NodoArbol<T> hijo : nodo.hijos) {
            preorden(hijo, lista);
        }
    }

    public ListaEnlazada<T> recorridoPostorden() {
        ListaEnlazada<T> lista = new ListaEnlazada<>();
        postorden(raiz, lista);
        return lista;
    }

    private void postorden(NodoArbol<T> nodo, ListaEnlazada<T> lista) {
        for (NodoArbol<T> hijo : nodo.hijos) {
            postorden(hijo, lista);
        }
        lista.agregar(nodo.getDato());
    }

    public ListaEnlazada<T> recorridoPorNiveles() {
        ListaEnlazada<T> lista = new ListaEnlazada<>();
        Cola<NodoArbol<T>> pendientes = new Cola<>();
        pendientes.encolar(raiz);
        while (!pendientes.estaVacia()) {
            NodoArbol<T> nodo = pendientes.desencolar();
            lista.agregar(nodo.getDato());
            for (NodoArbol<T> hijo : nodo.hijos) {
                pendientes.encolar(hijo);
            }
        }
        return lista;
    }

    public int sumarSubarbol(NodoArbol<T> nodo, ToIntFunction<? super T> valor) {
        validarPertenencia(nodo);
        return sumar(nodo, valor);
    }

    private int sumar(NodoArbol<T> nodo, ToIntFunction<? super T> valor) {
        int total = 0;
        for (NodoArbol<T> hijo : nodo.hijos) {
            total += sumar(hijo, valor);
        }
        return total + valor.applyAsInt(nodo.getDato());
    }
	
}
