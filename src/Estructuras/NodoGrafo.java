package Estructuras;

public class NodoGrafo<T> {

	final String id;
    T dato;
    int indice;
    final ListaEnlazada<Arista> salientes;
    final ListaEnlazada<Arista> entrantes;

    NodoGrafo(String id, T dato, int indice) {
        this.id = id;
        this.dato = dato;
        this.indice = indice;
        this.salientes = new ListaEnlazada<>();
        this.entrantes = new ListaEnlazada<>();
    }
	
}
