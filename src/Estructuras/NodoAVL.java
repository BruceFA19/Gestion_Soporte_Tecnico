package Estructuras;

import java.io.Serializable;

public class NodoAVL<K, V> implements Serializable {

	private static final long serialVersionUID = 1L;

    K clave;
    V valor;
    NodoAVL<K, V> izquierdo;
    NodoAVL<K, V> derecho;
    int altura;

    public NodoAVL(K clave, V valor) {
        this.clave = clave;
        this.valor = valor;
        this.izquierdo = null;
        this.derecho = null;
        this.altura = 1;
    }

    public K getClave() {
        return clave;
    }

    public V getValor() {
        return valor;
    }
	
}