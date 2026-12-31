package Estructuras;

import java.io.Serializable;

public class Arista implements Serializable {

	private static final long serialVersionUID = 1L;

    private final String origenId;
    private final String destinoId;
    int peso;

    Arista(String origenId, String destinoId, int peso) {
        this.origenId = origenId;
        this.destinoId = destinoId;
        this.peso = peso;
    }

    public String getOrigenId() {
        return origenId;
    }

    public String getDestinoId() {
        return destinoId;
    }

    public int getPeso() {
        return peso;
    }

    @Override
    public String toString() {
        return origenId + " -> " + destinoId + " (" + peso + ")";
    }
	
}
