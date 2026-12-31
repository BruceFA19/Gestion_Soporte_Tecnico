package Estructuras;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Comparator;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class ListaEnlazada<T> implements Iterable<T>, Serializable {

	private static final long serialVersionUID = 2L;

    private transient Nodo<T> cabeza;
    private transient Nodo<T> cola;
    private transient int tamanio;

    public ListaEnlazada() {
        this.cabeza = null;
        this.cola = null;
        this.tamanio = 0;
    }

    public void agregar(T dato) {
        Nodo<T> nuevoNodo = new Nodo<>(dato);
        if (estaVacia()) {
            cabeza = nuevoNodo;
            cola = nuevoNodo;
        } else {
            cola.setSiguiente(nuevoNodo);
            cola = nuevoNodo;
        }
        tamanio++;
    }

    public void agregarAlInicio(T dato) {
        Nodo<T> nuevoNodo = new Nodo<>(dato);
        nuevoNodo.setSiguiente(cabeza);
        cabeza = nuevoNodo;
        if (cola == null) {
            cola = nuevoNodo;
        }
        tamanio++;
    }

    public T obtener(int indice) {
        validarIndice(indice);
        Nodo<T> actual = cabeza;
        for (int i = 0; i < indice; i++) {
            actual = actual.getSiguiente();
        }
        return actual.getDato();
    }

    public T obtenerPrimero() {
        return estaVacia() ? null : cabeza.getDato();
    }

    public T obtenerUltimo() {
        return estaVacia() ? null : cola.getDato();
    }

    public int buscarIndice(T dato) {
        Nodo<T> actual = cabeza;
        int indice = 0;
        while (actual != null) {
            if (sonIguales(actual.getDato(), dato)) {
                return indice;
            }
            actual = actual.getSiguiente();
            indice++;
        }
        return -1;
    }

    public boolean contiene(T dato) {
        return buscarIndice(dato) >= 0;
    }

    public boolean estaVacia() {
        return cabeza == null;
    }

    public int getTamanio() {
        return tamanio;
    }

    public T eliminar(int indice) {
        validarIndice(indice);
        T datoEliminado;

        if (indice == 0) {
            datoEliminado = cabeza.getDato();
            cabeza = cabeza.getSiguiente();
            if (cabeza == null) {
                cola = null;
            }
        } else {
            Nodo<T> anterior = cabeza;
            for (int i = 0; i < indice - 1; i++) {
                anterior = anterior.getSiguiente();
            }
            Nodo<T> aEliminar = anterior.getSiguiente();
            datoEliminado = aEliminar.getDato();
            anterior.setSiguiente(aEliminar.getSiguiente());
            if (aEliminar == cola) {
                cola = anterior;
            }
            aEliminar.setSiguiente(null);
        }
        tamanio--;
        return datoEliminado;
    }

    public boolean eliminarEnPosicion(int indice) {
        if (indice < 0 || indice >= tamanio) {
            return false;
        }
        eliminar(indice);
        return true;
    }

    public boolean eliminarDato(T dato) {
        int indice = buscarIndice(dato);
        if (indice < 0) {
            return false;
        }
        eliminar(indice);
        return true;
    }

    public void vaciar() {
        cabeza = null;
        cola = null;
        tamanio = 0;
    }

    public void ordenar(Comparator<? super T> comparador) {
        if (tamanio < 2) {
            return;
        }
        cabeza = ordenarPorMezcla(cabeza, comparador);
        Nodo<T> actual = cabeza;
        while (actual.getSiguiente() != null) {
            actual = actual.getSiguiente();
        }
        cola = actual;
    }

    private Nodo<T> ordenarPorMezcla(Nodo<T> inicio, Comparator<? super T> comparador) {
        if (inicio == null || inicio.getSiguiente() == null) {
            return inicio;
        }
        Nodo<T> lento = inicio;
        Nodo<T> rapido = inicio.getSiguiente();
        while (rapido != null && rapido.getSiguiente() != null) {
            lento = lento.getSiguiente();
            rapido = rapido.getSiguiente().getSiguiente();
        }
        Nodo<T> segundaMitad = lento.getSiguiente();
        lento.setSiguiente(null);

        Nodo<T> izquierda = ordenarPorMezcla(inicio, comparador);
        Nodo<T> derecha = ordenarPorMezcla(segundaMitad, comparador);
        return mezclar(izquierda, derecha, comparador);
    }

    private Nodo<T> mezclar(Nodo<T> a, Nodo<T> b, Comparator<? super T> comparador) {
        Nodo<T> ficticio = new Nodo<>(null);
        Nodo<T> ultimo = ficticio;
        while (a != null && b != null) {
            if (comparador.compare(a.getDato(), b.getDato()) <= 0) {
                ultimo.setSiguiente(a);
                a = a.getSiguiente();
            } else {
                ultimo.setSiguiente(b);
                b = b.getSiguiente();
            }
            ultimo = ultimo.getSiguiente();
        }
        ultimo.setSiguiente(a != null ? a : b);
        return ficticio.getSiguiente();
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Nodo<T> actual = cabeza;

            @Override
            public boolean hasNext() {
                return actual != null;
            }

            @Override
            public T next() {
                if (actual == null) {
                    throw new NoSuchElementException("No hay más elementos en la lista");
                }
                T dato = actual.getDato();
                actual = actual.getSiguiente();
                return dato;
            }
        };
    }

    private void validarIndice(int indice) {
        if (indice < 0 || indice >= tamanio) {
            throw new IndexOutOfBoundsException("Índice fuera de rango: " + indice + " (tamaño " + tamanio + ")");
        }
    }

    private static boolean sonIguales(Object a, Object b) {
        return (b == null) ? (a == null) : b.equals(a);
    }

    private void writeObject(ObjectOutputStream salida) throws IOException {
        salida.defaultWriteObject();
        salida.writeInt(tamanio);
        for (Nodo<T> actual = cabeza; actual != null; actual = actual.getSiguiente()) {
            salida.writeObject(actual.getDato());
        }
    }

    @SuppressWarnings("unchecked")
    private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
        entrada.defaultReadObject();
        int cantidad = entrada.readInt();
        for (int i = 0; i < cantidad; i++) {
            agregar((T) entrada.readObject());
        }
    }
	
}
