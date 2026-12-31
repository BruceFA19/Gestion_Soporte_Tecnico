package Estructuras;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;

public class TablaHash<K, V> implements Serializable {

	private static final long serialVersionUID = 2L;

    private static final int CAPACIDAD_POR_DEFECTO = 100;
    private static final double FACTOR_CARGA_MAXIMO = 0.75;

    private transient NodoHash<K, V>[] arreglo;
    private transient int capacidad;
    private transient int tamanio;

    @SuppressWarnings("unchecked")
    public TablaHash(int capacidadInicial) {
        if (capacidadInicial <= 0) {
            throw new IllegalArgumentException("La capacidad inicial debe ser mayor que cero");
        }
        this.capacidad = capacidadInicial;
        this.arreglo = (NodoHash<K, V>[]) new NodoHash[capacidadInicial];
        this.tamanio = 0;
    }

    public TablaHash() {
        this(CAPACIDAD_POR_DEFECTO);
    }

    private int calcularIndice(K clave, int capacidadArreglo) {
        return Math.abs(clave.hashCode() % capacidadArreglo);
    }

    private void validarClave(K clave) {
        if (clave == null) {
            throw new IllegalArgumentException("La clave no puede ser nula");
        }
    }

    private NodoHash<K, V> buscarNodo(K clave) {
        if (clave == null) {
            return null;
        }
        NodoHash<K, V> actual = arreglo[calcularIndice(clave, capacidad)];
        while (actual != null) {
            if (actual.clave.equals(clave)) {
                return actual;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    public void insertar(K clave, V valor) {
        validarClave(clave);

        NodoHash<K, V> existente = buscarNodo(clave);
        if (existente != null) {
            existente.valor = valor;
            return;
        }

        int indice = calcularIndice(clave, capacidad);
        NodoHash<K, V> nuevoNodo = new NodoHash<>(clave, valor);
        nuevoNodo.siguiente = arreglo[indice];
        arreglo[indice] = nuevoNodo;
        tamanio++;

        if (tamanio > capacidad * FACTOR_CARGA_MAXIMO) {
            redimensionar();
        }
    }

    @SuppressWarnings("unchecked")
    private void redimensionar() {
        int nuevaCapacidad = capacidad * 2 + 1;
        NodoHash<K, V>[] nuevoArreglo = (NodoHash<K, V>[]) new NodoHash[nuevaCapacidad];

        for (int i = 0; i < capacidad; i++) {
            NodoHash<K, V> actual = arreglo[i];
            while (actual != null) {
                NodoHash<K, V> siguiente = actual.siguiente;
                int indice = calcularIndice(actual.clave, nuevaCapacidad);
                actual.siguiente = nuevoArreglo[indice];
                nuevoArreglo[indice] = actual;
                actual = siguiente;
            }
        }
        this.arreglo = nuevoArreglo;
        this.capacidad = nuevaCapacidad;
    }

    public V obtener(K clave) {
        NodoHash<K, V> nodo = buscarNodo(clave);
        return (nodo == null) ? null : nodo.valor;
    }

    public boolean contiene(K clave) {
        return buscarNodo(clave) != null;
    }

    public boolean eliminar(K clave) {
        if (clave == null) {
            return false;
        }
        int indice = calcularIndice(clave, capacidad);
        NodoHash<K, V> actual = arreglo[indice];
        NodoHash<K, V> anterior = null;

        while (actual != null) {
            if (actual.clave.equals(clave)) {
                if (anterior == null) {
                    arreglo[indice] = actual.siguiente;
                } else {
                    anterior.siguiente = actual.siguiente;
                }
                tamanio--;
                return true;
            }
            anterior = actual;
            actual = actual.siguiente;
        }
        return false;
    }

    public ListaEnlazada<V> obtenerValores() {
        ListaEnlazada<V> valores = new ListaEnlazada<>();
        for (int i = 0; i < capacidad; i++) {
            for (NodoHash<K, V> actual = arreglo[i]; actual != null; actual = actual.siguiente) {
                valores.agregar(actual.valor);
            }
        }
        return valores;
    }

    public ListaEnlazada<K> obtenerClaves() {
        ListaEnlazada<K> claves = new ListaEnlazada<>();
        for (int i = 0; i < capacidad; i++) {
            for (NodoHash<K, V> actual = arreglo[i]; actual != null; actual = actual.siguiente) {
                claves.agregar(actual.clave);
            }
        }
        return claves;
    }

    @SuppressWarnings("unchecked")
    public void vaciar() {
        this.arreglo = (NodoHash<K, V>[]) new NodoHash[CAPACIDAD_POR_DEFECTO];
        this.capacidad = CAPACIDAD_POR_DEFECTO;
        this.tamanio = 0;
    }

    public int getTamanio() {
        return tamanio;
    }

    public int getCapacidad() {
        return capacidad;
    }

    private void writeObject(ObjectOutputStream salida) throws IOException {
        salida.defaultWriteObject();
        salida.writeInt(capacidad);
        salida.writeInt(tamanio);
        for (int i = 0; i < capacidad; i++) {
            for (NodoHash<K, V> actual = arreglo[i]; actual != null; actual = actual.siguiente) {
                salida.writeObject(actual.clave);
                salida.writeObject(actual.valor);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
        entrada.defaultReadObject();
        int capacidadGuardada = entrada.readInt();
        int cantidad = entrada.readInt();
        this.capacidad = capacidadGuardada;
        this.arreglo = (NodoHash<K, V>[]) new NodoHash[capacidadGuardada];
        this.tamanio = 0;
        for (int i = 0; i < cantidad; i++) {
            K clave = (K) entrada.readObject();
            V valor = (V) entrada.readObject();
            insertar(clave, valor);
        }
    }
	
}
