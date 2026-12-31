package modelo.Catalogo;

import modelo.Enums.Especialidad;

public class TipoProblema extends ElementoCatalogo {

	private static final long serialVersionUID = 1L;

    public static final int COMPLEJIDAD_MINIMA = 1;
    public static final int COMPLEJIDAD_MAXIMA = 3;

    private final int complejidad;
    private final Especialidad especialidad;

    public TipoProblema(String id, String nombre, int complejidad, Especialidad especialidad) {
        super(id, nombre);
        if (complejidad < COMPLEJIDAD_MINIMA || complejidad > COMPLEJIDAD_MAXIMA) {
            throw new IllegalArgumentException("La complejidad debe estar entre " + COMPLEJIDAD_MINIMA + " y "
                    + COMPLEJIDAD_MAXIMA + " (recibido: " + complejidad + ")");
        }
        if (especialidad == null) {
            throw new IllegalArgumentException("La especialidad no puede ser nula");
        }
        this.complejidad = complejidad;
        this.especialidad = especialidad;
    }

    public int getComplejidad() {
        return complejidad;
    }

    public Especialidad getEspecialidad() {
        return especialidad;
    }

    @Override
    public boolean esSeleccionable() {
        return true;
    }
	
}
