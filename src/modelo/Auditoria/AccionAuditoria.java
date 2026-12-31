package modelo.Auditoria;

import modelo.Enums.TipoAccion;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class AccionAuditoria implements Serializable{

	private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static final String ACTOR_SISTEMA = "SISTEMA";

    private final TipoAccion tipo;
    private final String codigoTicket;
    private final String idUsuario;
    private final String detalle;
    private final LocalDateTime fecha;

    public AccionAuditoria(TipoAccion tipo, String codigoTicket, String idUsuario, String detalle, LocalDateTime fecha) {
        if (tipo == null) {
            throw new IllegalArgumentException("La acción necesita un tipo");
        }
        if (fecha == null) {
            throw new IllegalArgumentException("La acción necesita una fecha");
        }
        this.tipo = tipo;
        this.codigoTicket = (codigoTicket == null || codigoTicket.isBlank()) ? null : codigoTicket;
        this.idUsuario = (idUsuario == null || idUsuario.isBlank()) ? ACTOR_SISTEMA : idUsuario;
        this.detalle = (detalle == null) ? "" : detalle.trim();
        this.fecha = fecha;
    }

    public AccionAuditoria(TipoAccion tipo, String codigoTicket, String idUsuario, String detalle) {
        this(tipo, codigoTicket, idUsuario, detalle, LocalDateTime.now());
    }

    public TipoAccion getTipo() {
        return tipo;
    }

    public String getCodigoTicket() {
        return codigoTicket;
    }

    public String getIdUsuario() {
        return idUsuario;
    }

    public String getDetalle() {
        return detalle;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    @Override
    public String toString() {
        StringBuilder texto = new StringBuilder("[").append(fecha.format(FORMATO)).append("] ").append(tipo.getEtiqueta());
        if (codigoTicket != null) {
            texto.append(" | ").append(codigoTicket);
        }
        texto.append(" | ").append(idUsuario);
        if (!detalle.isEmpty()) {
            texto.append(" | ").append(detalle);
        }
        return texto.toString();
    }
	
}
