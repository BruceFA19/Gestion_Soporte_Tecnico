package modelo.Claves;

import java.io.Serializable;

public class ClavePrioridad implements Comparable<ClavePrioridad>, Serializable{

	private static final long serialVersionUID = 1L;

    private final int puntaje;
    private final long secuencia;

    public ClavePrioridad(int puntaje, long secuencia) {
        this.puntaje = puntaje;
        this.secuencia = secuencia;
    }

    public int getPuntaje() {
        return puntaje;
    }

    public long getSecuencia() {
        return secuencia;
    }

    public static ClavePrioridad primeraDelPuntaje(int puntaje) {
        return new ClavePrioridad(puntaje, Long.MIN_VALUE);
    }

    public static ClavePrioridad ultimaDelPuntaje(int puntaje) {
        return new ClavePrioridad(puntaje, Long.MAX_VALUE);
    }

    @Override
    public int compareTo(ClavePrioridad otra) {
        if (this.puntaje != otra.puntaje) {
            return Integer.compare(otra.puntaje, this.puntaje);
        }
        return Long.compare(this.secuencia, otra.secuencia);
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof ClavePrioridad)) {
            return false;
        }
        ClavePrioridad c = (ClavePrioridad) otro;
        return puntaje == c.puntaje && secuencia == c.secuencia;
    }

    @Override
    public int hashCode() {
        return 31 * Integer.hashCode(puntaje) + Long.hashCode(secuencia);
    }

    @Override
    public String toString() {
        return "P" + puntaje + "#" + secuencia;
    }
	
}
