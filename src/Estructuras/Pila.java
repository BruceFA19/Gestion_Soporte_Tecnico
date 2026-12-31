package Estructuras;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class Pila<T> implements Iterable<T>, Serializable  {

	private static final long serialVersionUID = 2L;

    private transient Nodo<T> cima;
    private transient int tamanio;

    public Pila() {
        this.cima = null;
        this.tamanio = 0;
    }

    public void apilar(T dato) {
        Nodo<T> nuevoNodo = new Nodo<>(dato);
        nuevoNodo.setSiguiente(cima);
        cima = nuevoNodo;
        tamanio++;
    }

    public T desapilar() {
        if (estaVacia()) {
            return null;
        }
        T datoSaliente = cima.getDato();
        cima = cima.getSiguiente();
        tamanio--;
        return datoSaliente;
    }

    public T obtenerCima() {
        return estaVacia() ? null : cima.getDato();
    }

    public boolean estaVacia() {
        return cima == null;
    }

    public int getTamanio() {
        return tamanio;
    }

    public void vaciar() {
        cima = null;
        tamanio = 0;
    }

    public ListaEnlazada<T> toListaEnlazada() {
        ListaEnlazada<T> lista = new ListaEnlazada<>();
        for (T dato : this) {
            lista.agregar(dato);
        }
        return lista;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Nodo<T> actual = cima;

            @Override
            public boolean hasNext() {
                return actual != null;
            }

            @Override
            public T next() {
                if (actual == null) {
                    throw new NoSuchElementException("No hay más elementos en la pila");
                }
                T dato = actual.getDato();
                actual = actual.getSiguiente();
                return dato;
            }
        };
    }

    private void writeObject(ObjectOutputStream salida) throws IOException {
        salida.defaultWriteObject();
        salida.writeInt(tamanio);
        Object[] elementos = new Object[tamanio];
        int i = 0;
        for (Nodo<T> actual = cima; actual != null; actual = actual.getSiguiente()) {
            elementos[i++] = actual.getDato();
        }
        for (int j = tamanio - 1; j >= 0; j--) {
            salida.writeObject(elementos[j]);
        }
    }

    @SuppressWarnings("unchecked")
    private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
        entrada.defaultReadObject();
        int cantidad = entrada.readInt();
        for (int i = 0; i < cantidad; i++) {
            apilar((T) entrada.readObject());
        }
    }
	
}
