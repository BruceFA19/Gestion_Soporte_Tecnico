package Estructuras;

import java.io.Serializable;

public class NodoArbol <T> implements Serializable{

	private static final long serialVersionUID = 1L;

    private T dato;
    NodoArbol<T> padre;
    final ListaEnlazada<NodoArbol<T>> hijos;

    NodoArbol(T dato, NodoArbol<T> padre) {
        this.dato = dato;
        this.padre = padre;
        this.hijos = new ListaEnlazada<>();
    }

    public T getDato() {
        return dato;
    }

    public void setDato(T dato) {
        this.dato = dato;
    }

    public NodoArbol<T> getPadre() {
        return padre;
    }

    public Iterable<NodoArbol<T>> getHijos() {
        return hijos;
    }

    public int getCantidadHijos() {
        return hijos.getTamanio();
    }

    public NodoArbol<T> obtenerHijo(int indice) {
        return hijos.obtener(indice);
    }

    public boolean esRaiz() {
        return padre == null;
    }

    public boolean esHoja() {
        return hijos.estaVacia();
    }
	
}
