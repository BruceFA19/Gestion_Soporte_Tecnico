package modelo.Catalogo;

import java.io.Serializable;

public abstract class ElementoCatalogo implements Serializable {

	private static final long serialVersionUID = 1L;

    private final String id;
    private String nombre;

    protected ElementoCatalogo(String id, String nombre) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El identificador del elemento del catálogo no puede estar vacío");
        }
        this.id = id;
        this.nombre = validarNombre(nombre);
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del elemento del catálogo no puede estar vacío");
        }
        return nombre.trim();
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = validarNombre(nombre);
    }

    public abstract boolean esSeleccionable();

    @Override
    public String toString() {
        return nombre;
    }
	
}
