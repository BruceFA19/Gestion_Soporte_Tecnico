package modelo.Organizacion;

import modelo.Enums.TipoEquipo;
import java.io.Serializable;


public class Equipo implements Serializable{

	private static final long serialVersionUID = 1L;

    private final String id;
    private final TipoEquipo tipo;
    private final String idAgencia;
    private String nombre;

    public Equipo(String id, String nombre, TipoEquipo tipo, String idAgencia) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El identificador del equipo no puede estar vacío");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del equipo no puede estar vacío");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de equipo no puede ser nulo");
        }
        if (idAgencia == null || idAgencia.isBlank()) {
            throw new IllegalArgumentException("El equipo debe pertenecer a una agencia");
        }
        this.id = id;
        this.nombre = nombre.trim();
        this.tipo = tipo;
        this.idAgencia = idAgencia;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del equipo no puede estar vacío");
        }
        this.nombre = nombre.trim();
    }

    public TipoEquipo getTipo() {
        return tipo;
    }

    public String getIdAgencia() {
        return idAgencia;
    }

    @Override
    public String toString() {
        return id + " - " + nombre;
    }
	
}
