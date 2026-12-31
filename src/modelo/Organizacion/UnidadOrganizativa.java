package modelo.Organizacion;

import modelo.Enums.TipoUnidad;
import java.io.Serializable;

public class UnidadOrganizativa implements Serializable{

	private static final long serialVersionUID = 1L;

    public static final int CRITICIDAD_MINIMA = 1;
    public static final int CRITICIDAD_MAXIMA = 3;

    private final String id;
    private final TipoUnidad tipo;
    private String nombre;
    private int criticidad;

    public UnidadOrganizativa(String id, String nombre, TipoUnidad tipo, int criticidad) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El identificador de la unidad no puede estar vacío");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de unidad no puede ser nulo");
        }
        this.id = id;
        this.tipo = tipo;
        this.nombre = validarNombre(nombre);
        this.criticidad = (tipo == TipoUnidad.DEPARTAMENTO) ? validarCriticidad(criticidad) : 0;
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la unidad no puede estar vacío");
        }
        return nombre.trim();
    }

    private static int validarCriticidad(int criticidad) {
        if (criticidad < CRITICIDAD_MINIMA || criticidad > CRITICIDAD_MAXIMA) {
            throw new IllegalArgumentException("La criticidad debe estar entre " + CRITICIDAD_MINIMA + " y "
                    + CRITICIDAD_MAXIMA + " (recibido: " + criticidad + ")");
        }
        return criticidad;
    }

    public String getId() {
        return id;
    }

    public TipoUnidad getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = validarNombre(nombre);
    }

    public int getCriticidad() {
        return criticidad;
    }

    public void setCriticidad(int criticidad) {
        if (tipo != TipoUnidad.DEPARTAMENTO) {
            throw new IllegalStateException("Solo los departamentos tienen criticidad");
        }
        this.criticidad = validarCriticidad(criticidad);
    }

    @Override
    public String toString() {
        return nombre;
    }
	
}
