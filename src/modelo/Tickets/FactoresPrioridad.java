package modelo.Tickets;

import modelo.Enums.NivelPrioridad;
import java.io.Serializable;

public final class FactoresPrioridad implements Serializable{

	private static final long serialVersionUID = 1L;

    public static final int MINIMO = 1;
    public static final int MAXIMO = 3;

    private final int alcance;
    private final int bloqueo;
    private final int criticidadDepartamento;
    private final int complejidad;

    public FactoresPrioridad(int alcance, int bloqueo, int criticidadDepartamento, int complejidad) {
        this.alcance = validar(alcance, "El alcance");
        this.bloqueo = validar(bloqueo, "El bloqueo");
        this.criticidadDepartamento = validar(criticidadDepartamento, "La criticidad del departamento");
        this.complejidad = validar(complejidad, "La complejidad");
    }

    private static int validar(int valor, String nombre) {
        if (valor < MINIMO || valor > MAXIMO) {
            throw new IllegalArgumentException(nombre + " debe estar entre " + MINIMO + " y " + MAXIMO + " (recibido: " + valor + ")");
        }
        return valor;
    }

    public int getAlcance() {
        return alcance;
    }

    public int getBloqueo() {
        return bloqueo;
    }

    public int getCriticidadDepartamento() {
        return criticidadDepartamento;
    }

    public int getComplejidad() {
        return complejidad;
    }

    public int getPuntajeTotal() {
        return alcance + bloqueo + criticidadDepartamento + complejidad;
    }

    public NivelPrioridad getNivel() {
        return NivelPrioridad.desdePuntaje(getPuntajeTotal());
    }

    public int getHorasLimite() {
        return getNivel().getHorasLimite();
    }

    public String getDetalle() {
        return "Alcance " + alcance + " + Bloqueo " + bloqueo + " + Criticidad del departamento " + criticidadDepartamento
                + " + Complejidad " + complejidad + " = " + getPuntajeTotal() + " (" + getNivel().getEtiqueta() + ")";
    }

    @Override
    public String toString() {
        return getDetalle();
    }
	
}
