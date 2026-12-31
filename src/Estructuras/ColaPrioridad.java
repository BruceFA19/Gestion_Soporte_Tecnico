package Estructuras;

import java.io.Serializable;

public class ColaPrioridad<T extends Comparable<T>> implements Serializable {

	private static final long serialVersionUID = 2L;
    private static final int CAPACIDAD_INICIAL = 16;

    private static class Entrada<E> implements Serializable {
        private static final long serialVersionUID = 1L;
        final E dato;
        final long llegada;

        Entrada(E dato, long llegada) {
            this.dato = dato;
            this.llegada = llegada;
        }
    }

    private Entrada<T>[] monticulo;
    private int tamanio;
    private long contadorLlegada;

    @SuppressWarnings("unchecked")
    public ColaPrioridad() {
        this.monticulo = (Entrada<T>[]) new Entrada[CAPACIDAD_INICIAL];
        this.tamanio = 0;
        this.contadorLlegada = 0;
    }

    public void encolar(T dato) {
        if (dato == null) {
            throw new IllegalArgumentException("No se puede encolar un dato nulo");
        }
        if (tamanio == monticulo.length) {
            duplicarCapacidad();
        }
        monticulo[tamanio] = new Entrada<>(dato, contadorLlegada++);
        subir(tamanio);
        tamanio++;
    }

    public T desencolar() {
        if (estaVacia()) {
            return null;
        }
        T datoSaliente = monticulo[0].dato;
        eliminarEnIndice(0);
        return datoSaliente;
    }

    public T verFrente() {
        return estaVacia() ? null : monticulo[0].dato;
    }

    public boolean eliminar(T dato) {
        int indice = buscarIndice(dato);
        if (indice < 0) {
            return false;
        }
        eliminarEnIndice(indice);
        return true;
    }

    public boolean contiene(T dato) {
        return buscarIndice(dato) >= 0;
    }

    public boolean estaVacia() {
        return tamanio == 0;
    }

    public int getTamanio() {
        return tamanio;
    }

    public void vaciar() {
        for (int i = 0; i < tamanio; i++) {
            monticulo[i] = null;
        }
        tamanio = 0;
    }

    public ListaEnlazada<T> toListaEnlazada() {
        ColaPrioridad<T> copia = new ColaPrioridad<>();
        copia.monticulo = copiarArreglo(monticulo, tamanio, monticulo.length);
        copia.tamanio = this.tamanio;
        copia.contadorLlegada = this.contadorLlegada;

        ListaEnlazada<T> resultado = new ListaEnlazada<>();
        while (!copia.estaVacia()) {
            resultado.agregar(copia.desencolar());
        }
        return resultado;
    }

    private boolean tieneMasPrioridad(Entrada<T> a, Entrada<T> b) {
        int comparacion = a.dato.compareTo(b.dato);
        if (comparacion != 0) {
            return comparacion > 0;
        }
        return a.llegada < b.llegada;
    }

    private void subir(int indice) {
        while (indice > 0) {
            int padre = (indice - 1) / 2;
            if (tieneMasPrioridad(monticulo[indice], monticulo[padre])) {
                intercambiar(indice, padre);
                indice = padre;
            } else {
                break;
            }
        }
    }

    private void bajar(int indice) {
        while (true) {
            int izquierdo = 2 * indice + 1;
            int derecho = izquierdo + 1;
            int masUrgente = indice;

            if (izquierdo < tamanio && tieneMasPrioridad(monticulo[izquierdo], monticulo[masUrgente])) {
                masUrgente = izquierdo;
            }
            if (derecho < tamanio && tieneMasPrioridad(monticulo[derecho], monticulo[masUrgente])) {
                masUrgente = derecho;
            }
            if (masUrgente == indice) {
                break;
            }
            intercambiar(indice, masUrgente);
            indice = masUrgente;
        }
    }

    private void eliminarEnIndice(int indice) {
        int ultimo = tamanio - 1;
        if (indice == ultimo) {
            monticulo[ultimo] = null;
            tamanio--;
            return;
        }
        monticulo[indice] = monticulo[ultimo];
        monticulo[ultimo] = null;
        tamanio--;
        bajar(indice);
        subir(indice);
    }

    private void intercambiar(int i, int j) {
        Entrada<T> temporal = monticulo[i];
        monticulo[i] = monticulo[j];
        monticulo[j] = temporal;
    }

    private int buscarIndice(T dato) {
        if (dato == null) {
            return -1;
        }
        for (int i = 0; i < tamanio; i++) {
            if (monticulo[i].dato.equals(dato)) {
                return i;
            }
        }
        return -1;
    }

    private void duplicarCapacidad() {
        monticulo = copiarArreglo(monticulo, tamanio, monticulo.length * 2);
    }

    @SuppressWarnings("unchecked")
    private Entrada<T>[] copiarArreglo(Entrada<T>[] origen, int cantidad, int nuevaCapacidad) {
        Entrada<T>[] destino = (Entrada<T>[]) new Entrada[nuevaCapacidad];
        System.arraycopy(origen, 0, destino, 0, cantidad);
        return destino;
    }
	
}
