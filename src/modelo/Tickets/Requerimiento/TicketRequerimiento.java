package modelo.Tickets.Requerimiento;

import modelo.Catalogo.TipoServicio;
import modelo.Enums.Especialidad;
import modelo.Tickets.Ticket;
import modelo.Users.Solicitante;
import java.time.LocalDateTime;

public class TicketRequerimiento extends Ticket{

	private static final long serialVersionUID = 1L;

    private final TipoServicio tipoServicio;
    private boolean aprobado;
    private boolean rechazado;
    private String motivoRechazo;

    public TicketRequerimiento(long secuencia, Solicitante solicitante, String titulo, String descripcion,
                               TipoServicio tipoServicio, LocalDateTime fechaCreacion) {
        super(secuencia, solicitante, titulo, descripcion, fechaCreacion,
                criticidadDe(solicitante), exigir(tipoServicio).getTiempoEntregaHoras());
        this.tipoServicio = tipoServicio;
        this.aprobado = !tipoServicio.isRequiereAprobacion();
        this.rechazado = false;
    }

    public TicketRequerimiento(long secuencia, Solicitante solicitante, String titulo, String descripcion,
                               TipoServicio tipoServicio) {
        this(secuencia, solicitante, titulo, descripcion, tipoServicio, LocalDateTime.now());
    }

    private static int criticidadDe(Solicitante solicitante) {
        if (solicitante == null) {
            throw new IllegalArgumentException("El ticket necesita un solicitante");
        }
        return solicitante.getCriticidadDepartamento();
    }

    private static TipoServicio exigir(TipoServicio tipoServicio) {
        if (tipoServicio == null) {
            throw new IllegalArgumentException("El requerimiento necesita un tipo de servicio");
        }
        return tipoServicio;
    }

    public TipoServicio getTipoServicio() {
        return tipoServicio;
    }

    public void aprobar() {
        if (!requiereAprobacionPendiente()) {
            throw new IllegalStateException("El requerimiento " + getCodigoTicket() + " no está pendiente de aprobación");
        }
        aprobado = true;
    }

    public void rechazar(String motivo, LocalDateTime momento) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el motivo del rechazo");
        }
        if (!requiereAprobacionPendiente()) {
            throw new IllegalStateException("El requerimiento " + getCodigoTicket() + " no está pendiente de aprobación");
        }
        cancelar(momento);
        rechazado = true;
        motivoRechazo = motivo.trim();
    }

    public boolean isAprobado() {
        return aprobado;
    }

    public boolean isRechazado() {
        return rechazado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    @Override
    public boolean requiereAprobacionPendiente() {
        return tipoServicio.isRequiereAprobacion() && !aprobado && !rechazado && getEstado().esActivo();
    }

    public String getEstadoAprobacion() {
        if (!tipoServicio.isRequiereAprobacion()) {
            return "No requiere aprobación";
        }
        if (rechazado) {
            return "Rechazado";
        }
        return aprobado ? "Aprobado" : "Pendiente de aprobación";
    }

    @Override
    public String getTipoTicket() {
        return "Requerimiento";
    }

    @Override
    public String getNombreTipo() {
        return tipoServicio.getNombre();
    }

    @Override
    public Especialidad getEspecialidadRequerida() {
        return tipoServicio.getEspecialidad();
    }

    @Override
    public String getJustificacionPrioridad() {
        String texto = "Requerimiento: criticidad del departamento " + getSolicitante().getCriticidadDepartamento()
                + " | Plazo de entrega " + tipoServicio.getTiempoEntregaHoras() + " horas";
        if (getNivelEscalamiento() > 0) {
            texto += " | Escalado " + getNivelEscalamiento() + (getNivelEscalamiento() == 1 ? " vez" : " veces") + " por SLA";
        }
        return texto;
    }
	
}
