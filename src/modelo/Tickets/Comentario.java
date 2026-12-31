package modelo.Tickets;

import java.io.Serializable;
import java.time.LocalDateTime;

public final class Comentario implements Serializable{

	private static final long serialVersionUID = 1L;

    private final String idAutor;
    private final String nombreAutor;
    private final String texto;
    private final LocalDateTime fechaCreacion;

    public Comentario(String idAutor, String nombreAutor, String texto) {
        this(idAutor, nombreAutor, texto, LocalDateTime.now());
    }

    public Comentario(String idAutor, String nombreAutor, String texto, LocalDateTime fechaCreacion) {
        if (idAutor == null || idAutor.isBlank()) {
            throw new IllegalArgumentException("El comentario necesita un autor");
        }
        if (nombreAutor == null || nombreAutor.isBlank()) {
            throw new IllegalArgumentException("El comentario necesita el nombre del autor");
        }
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El comentario no puede estar vacío");
        }
        if (fechaCreacion == null) {
            throw new IllegalArgumentException("El comentario necesita una fecha");
        }
        this.idAutor = idAutor;
        this.nombreAutor = nombreAutor;
        this.texto = texto.trim();
        this.fechaCreacion = fechaCreacion;
    }

    public String getIdAutor() {
        return idAutor;
    }

    public String getNombreAutor() {
        return nombreAutor;
    }

    public String getTexto() {
        return texto;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    @Override
    public String toString() {
        return nombreAutor + ": " + texto;
    }
	
}
