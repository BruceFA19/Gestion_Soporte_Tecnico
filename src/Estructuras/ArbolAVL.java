package Estructuras;

import java.io.Serializable;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class ArbolAVL<K extends Comparable<K>, V> implements Iterable<V>, Serializable {

	private static final long serialVersionUID = 1L;

    private NodoAVL<K, V> raiz;
    private int tamanio;

    public ArbolAVL() {
        this.raiz = null;
        this.tamanio = 0;
    }

    public int getTamanio() {
        return tamanio;
    }

    public boolean estaVacio() {
        return raiz == null;
    }

    public int getAltura() {
        return altura(raiz);
    }

    public void vaciar() {
        raiz = null;
        tamanio = 0;
    }

    public V buscar(K clave) {
        NodoAVL<K, V> nodo = buscarNodo(clave);
        return (nodo == null) ? null : nodo.valor;
    }

    public boolean contiene(K clave) {
        return buscarNodo(clave) != null;
    }

    private NodoAVL<K, V> buscarNodo(K clave) {
        if (clave == null) {
            return null;
        }
        NodoAVL<K, V> actual = raiz;
        while (actual != null) {
            int comparacion = clave.compareTo(actual.clave);
            if (comparacion == 0) {
                return actual;
            }
            actual = (comparacion < 0) ? actual.izquierdo : actual.derecho;
        }
        return null;
    }

    public V obtenerMinimo() {
        return estaVacio() ? null : minimoNodo(raiz).valor;
    }

    public V obtenerMaximo() {
        return estaVacio() ? null : maximoNodo(raiz).valor;
    }

    public K obtenerClaveMinima() {
        return estaVacio() ? null : minimoNodo(raiz).clave;
    }

    public K obtenerClaveMaxima() {
        return estaVacio() ? null : maximoNodo(raiz).clave;
    }

    public V eliminarMinimo() {
        if (estaVacio()) {
            return null;
        }
        NodoAVL<K, V> minimo = minimoNodo(raiz);
        V valor = minimo.valor;
        eliminar(minimo.clave);
        return valor;
    }

    public V eliminarMaximo() {
        if (estaVacio()) {
            return null;
        }
        NodoAVL<K, V> maximo = maximoNodo(raiz);
        V valor = maximo.valor;
        eliminar(maximo.clave);
        return valor;
    }

    private NodoAVL<K, V> minimoNodo(NodoAVL<K, V> nodo) {
        while (nodo.izquierdo != null) {
            nodo = nodo.izquierdo;
        }
        return nodo;
    }

    private NodoAVL<K, V> maximoNodo(NodoAVL<K, V> nodo) {
        while (nodo.derecho != null) {
            nodo = nodo.derecho;
        }
        return nodo;
    }

    public boolean insertar(K clave, V valor) {
        if (clave == null) {
            throw new IllegalArgumentException("La clave no puede ser nula");
        }
        int tamanioAntes = tamanio;
        raiz = insertar(raiz, clave, valor);
        return tamanio > tamanioAntes;
    }

    private NodoAVL<K, V> insertar(NodoAVL<K, V> nodo, K clave, V valor) {
        if (nodo == null) {
            tamanio++;
            return new NodoAVL<>(clave, valor);
        }
        int comparacion = clave.compareTo(nodo.clave);
        if (comparacion < 0) {
            nodo.izquierdo = insertar(nodo.izquierdo, clave, valor);
        } else if (comparacion > 0) {
            nodo.derecho = insertar(nodo.derecho, clave, valor);
        } else {
            nodo.valor = valor;
            return nodo;
        }
        return balancear(nodo);
    }

    public boolean eliminar(K clave) {
        if (clave == null) {
            return false;
        }
        int tamanioAntes = tamanio;
        raiz = eliminar(raiz, clave);
        return tamanio < tamanioAntes;
    }

    private NodoAVL<K, V> eliminar(NodoAVL<K, V> nodo, K clave) {
        if (nodo == null) {
            return null;
        }
        int comparacion = clave.compareTo(nodo.clave);
        if (comparacion < 0) {
            nodo.izquierdo = eliminar(nodo.izquierdo, clave);
        } else if (comparacion > 0) {
            nodo.derecho = eliminar(nodo.derecho, clave);
        } else {
            tamanio--;
            if (nodo.izquierdo == null) {
                return nodo.derecho;
            }
            if (nodo.derecho == null) {
                return nodo.izquierdo;
            }
            NodoAVL<K, V> sucesor = minimoNodo(nodo.derecho);
            nodo.clave = sucesor.clave;
            nodo.valor = sucesor.valor;
            nodo.derecho = eliminarNodoMinimo(nodo.derecho);
        }
        return balancear(nodo);
    }

    private NodoAVL<K, V> eliminarNodoMinimo(NodoAVL<K, V> nodo) {
        if (nodo.izquierdo == null) {
            return nodo.derecho;
        }
        nodo.izquierdo = eliminarNodoMinimo(nodo.izquierdo);
        return balancear(nodo);
    }

    private int altura(NodoAVL<K, V> nodo) {
        return (nodo == null) ? 0 : nodo.altura;
    }

    private void actualizarAltura(NodoAVL<K, V> nodo) {
        nodo.altura = 1 + Math.max(altura(nodo.izquierdo), altura(nodo.derecho));
    }

    private int factorBalance(NodoAVL<K, V> nodo) {
        return (nodo == null) ? 0 : altura(nodo.izquierdo) - altura(nodo.derecho);
    }

    private NodoAVL<K, V> balancear(NodoAVL<K, V> nodo) {
        actualizarAltura(nodo);
        int factor = factorBalance(nodo);

        if (factor > 1) {
            if (factorBalance(nodo.izquierdo) < 0) {
                nodo.izquierdo = rotarIzquierda(nodo.izquierdo);
            }
            return rotarDerecha(nodo);
        }
        if (factor < -1) {
            if (factorBalance(nodo.derecho) > 0) {
                nodo.derecho = rotarDerecha(nodo.derecho);
            }
            return rotarIzquierda(nodo);
        }
        return nodo;
    }

    private NodoAVL<K, V> rotarDerecha(NodoAVL<K, V> y) {
        NodoAVL<K, V> x = y.izquierdo;
        y.izquierdo = x.derecho;
        x.derecho = y;
        actualizarAltura(y);
        actualizarAltura(x);
        return x;
    }

    private NodoAVL<K, V> rotarIzquierda(NodoAVL<K, V> x) {
        NodoAVL<K, V> y = x.derecho;
        x.derecho = y.izquierdo;
        y.izquierdo = x;
        actualizarAltura(x);
        actualizarAltura(y);
        return y;
    }

    public ListaEnlazada<V> obtenerRango(K desde, K hasta) {
        ListaEnlazada<V> resultado = new ListaEnlazada<>();
        if (desde != null && hasta != null && desde.compareTo(hasta) > 0) {
            return resultado;
        }
        recorrerRango(raiz, desde, hasta, resultado);
        return resultado;
    }

    private void recorrerRango(NodoAVL<K, V> nodo, K desde, K hasta, ListaEnlazada<V> resultado) {
        if (nodo == null) {
            return;
        }
        if (desde == null || nodo.clave.compareTo(desde) > 0) {
            recorrerRango(nodo.izquierdo, desde, hasta, resultado);
        }
        boolean cumpleDesde = (desde == null) || nodo.clave.compareTo(desde) >= 0;
        boolean cumpleHasta = (hasta == null) || nodo.clave.compareTo(hasta) <= 0;
        if (cumpleDesde && cumpleHasta) {
            resultado.agregar(nodo.valor);
        }
        if (hasta == null || nodo.clave.compareTo(hasta) < 0) {
            recorrerRango(nodo.derecho, desde, hasta, resultado);
        }
    }

    public ListaEnlazada<V> aLista() {
        ListaEnlazada<V> lista = new ListaEnlazada<>();
        for (V valor : this) {
            lista.agregar(valor);
        }
        return lista;
    }

    public ListaEnlazada<V> aListaDescendente() {
        ListaEnlazada<V> lista = new ListaEnlazada<>();
        recorrerDescendente(raiz, lista);
        return lista;
    }

    private void recorrerDescendente(NodoAVL<K, V> nodo, ListaEnlazada<V> lista) {
        if (nodo == null) {
            return;
        }
        recorrerDescendente(nodo.derecho, lista);
        lista.agregar(nodo.valor);
        recorrerDescendente(nodo.izquierdo, lista);
    }

    public ListaEnlazada<K> claves() {
        ListaEnlazada<K> lista = new ListaEnlazada<>();
        agregarClaves(raiz, lista);
        return lista;
    }

    private void agregarClaves(NodoAVL<K, V> nodo, ListaEnlazada<K> lista) {
        if (nodo == null) {
            return;
        }
        agregarClaves(nodo.izquierdo, lista);
        lista.agregar(nodo.clave);
        agregarClaves(nodo.derecho, lista);
    }

    @Override
    public Iterator<V> iterator() {
        return new Iterator<V>() {
            private final Pila<NodoAVL<K, V>> pendientes = iniciar();

            private Pila<NodoAVL<K, V>> iniciar() {
                Pila<NodoAVL<K, V>> pila = new Pila<>();
                apilarRamaIzquierda(pila, raiz);
                return pila;
            }

            private void apilarRamaIzquierda(Pila<NodoAVL<K, V>> pila, NodoAVL<K, V> nodo) {
                while (nodo != null) {
                    pila.apilar(nodo);
                    nodo = nodo.izquierdo;
                }
            }

            @Override
            public boolean hasNext() {
                return !pendientes.estaVacia();
            }

            @Override
            public V next() {
                if (pendientes.estaVacia()) {
                    throw new NoSuchElementException("No hay más elementos en el árbol");
                }
                NodoAVL<K, V> nodo = pendientes.desapilar();
                apilarRamaIzquierda(pendientes, nodo.derecho);
                return nodo.valor;
            }
        };
    }

    public boolean esValido() {
        return verificar(raiz, null, null) >= 0 && contarNodos(raiz) == tamanio;
    }

    private int verificar(NodoAVL<K, V> nodo, K minimo, K maximo) {
        if (nodo == null) {
            return 0;
        }
        if (minimo != null && nodo.clave.compareTo(minimo) <= 0) {
            return -1;
        }
        if (maximo != null && nodo.clave.compareTo(maximo) >= 0) {
            return -1;
        }
        int alturaIzquierda = verificar(nodo.izquierdo, minimo, nodo.clave);
        int alturaDerecha = verificar(nodo.derecho, nodo.clave, maximo);
        if (alturaIzquierda < 0 || alturaDerecha < 0) {
            return -1;
        }
        if (Math.abs(alturaIzquierda - alturaDerecha) > 1) {
            return -1;
        }
        int alturaReal = 1 + Math.max(alturaIzquierda, alturaDerecha);
        return (nodo.altura == alturaReal) ? alturaReal : -1;
    }

    private int contarNodos(NodoAVL<K, V> nodo) {
        return (nodo == null) ? 0 : 1 + contarNodos(nodo.izquierdo) + contarNodos(nodo.derecho);
    }
	
}
