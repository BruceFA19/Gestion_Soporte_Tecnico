package Estructuras;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class Cola<T> implements Iterable<T>, Serializable {

	private static final long serialVersionUID = 1L;

    private transient Nodo<T> frente;
    private transient Nodo<T> fin;
    private transient int tamanio;

    public Cola() {
        this.frente = null;
        this.fin = null;
        this.tamanio = 0;
    }

    public void encolar(T dato) {
        Nodo<T> nuevoNodo = new Nodo<>(dato);
        if (estaVacia()) {
            frente = nuevoNodo;
        } else {
            fin.setSiguiente(nuevoNodo);
        }
        fin = nuevoNodo;
        tamanio++;
    }

    public T desencolar() {
        if (estaVacia()) {
            return null;
        }
        T datoSaliente = frente.getDato();
        frente = frente.getSiguiente();
        if (frente == null) {
            fin = null;
        }
        tamanio--;
        return datoSaliente;
    }

    public T verFrente() {
        return estaVacia() ? null : frente.getDato();
    }

    public boolean estaVacia() {
        return frente == null;
    }

    public int getTamanio() {
        return tamanio;
    }

    public void vaciar() {
        frente = null;
        fin = null;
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
            private Nodo<T> actual = frente;

            @Override
            public boolean hasNext() {
                return actual != null;
            }

            @Override
            public T next() {
                if (actual == null) {
                    throw new NoSuchElementException("No hay más elementos en la cola");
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
        for (Nodo<T> actual = frente; actual != null; actual = actual.getSiguiente()) {
            salida.writeObject(actual.getDato());
        }
    }

    @SuppressWarnings("unchecked")
    private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
        entrada.defaultReadObject();
        int cantidad = entrada.readInt();
        for (int i = 0; i < cantidad; i++) {
            encolar((T) entrada.readObject());
        }
    }
	
}
