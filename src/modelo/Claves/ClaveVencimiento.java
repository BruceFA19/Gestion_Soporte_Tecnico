package modelo.Claves;


import java.io.Serializable;
import java.time.LocalDateTime;

public class ClaveVencimiento implements Comparable<ClaveVencimiento>, Serializable {

	private static final long serialVersionUID = 1L;

    private final LocalDateTime fechaLimite;
    private final long secuencia;

    public ClaveVencimiento(LocalDateTime fechaLimite, long secuencia) {
        if (fechaLimite == null) {
            throw new IllegalArgumentException("La fecha límite no puede ser nula");
        }
        this.fechaLimite = fechaLimite;
        this.secuencia = secuencia;
    }

    public LocalDateTime getFechaLimite() {
        return fechaLimite;
    }

    public long getSecuencia() {
        return secuencia;
    }

    public static ClaveVencimiento desdeFecha(LocalDateTime fecha) {
        return new ClaveVencimiento(fecha, Long.MIN_VALUE);
    }

    public static ClaveVencimiento hastaFecha(LocalDateTime fecha) {
        return new ClaveVencimiento(fecha, Long.MAX_VALUE);
    }

    @Override
    public int compareTo(ClaveVencimiento otra) {
        int comparacionFecha = this.fechaLimite.compareTo(otra.fechaLimite);
        if (comparacionFecha != 0) {
            return comparacionFecha;
        }
        return Long.compare(this.secuencia, otra.secuencia);
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof ClaveVencimiento)) {
            return false;
        }
        ClaveVencimiento c = (ClaveVencimiento) otro;
        return fechaLimite.equals(c.fechaLimite) && secuencia == c.secuencia;
    }

    @Override
    public int hashCode() {
        return 31 * fechaLimite.hashCode() + Long.hashCode(secuencia);
    }

    @Override
    public String toString() {
        return fechaLimite + "#" + secuencia;
    }
    
}
