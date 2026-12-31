package Estructuras;

import java.io.Serializable;

public class RutaVisita implements Serializable{

	private static final long serialVersionUID = 1L;

    private final String inicio;
    private final ListaEnlazada<String> paradas;
    private final long distanciaTotal;
    private final ListaEnlazada<String> noAlcanzables;

    public RutaVisita(String inicio, ListaEnlazada<String> paradas, long distanciaTotal,
                      ListaEnlazada<String> noAlcanzables) {
        this.inicio = inicio;
        this.paradas = paradas;
        this.distanciaTotal = distanciaTotal;
        this.noAlcanzables = noAlcanzables;
    }

    public String getInicio() {
        return inicio;
    }

    public ListaEnlazada<String> getParadas() {
        return paradas;
    }

    public long getDistanciaTotal() {
        return distanciaTotal;
    }

    public ListaEnlazada<String> getNoAlcanzables() {
        return noAlcanzables;
    }

    @Override
    public String toString() {
        StringBuilder texto = new StringBuilder(inicio);
        for (String parada : paradas) {
            texto.append(" > ").append(parada);
        }
        return texto + " (" + distanciaTotal + ")";
    }
	
}
