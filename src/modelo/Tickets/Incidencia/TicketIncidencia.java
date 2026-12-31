package modelo.Tickets.Incidencia;

import modelo.Catalogo.TipoProblema;
import modelo.Enums.Especialidad;
import modelo.Organizacion.Equipo;
import modelo.Tickets.FactoresPrioridad;
import modelo.Tickets.Ticket;
import modelo.Users.Solicitante;
import java.time.LocalDateTime;

public class TicketIncidencia extends Ticket {

	private static final long serialVersionUID = 1L;

    private final TipoProblema tipoProblema;
    private final Equipo equipoAfectado;
    private final FactoresPrioridad factores;
    private final String contextoPriorizacion;

    public TicketIncidencia(long secuencia, Solicitante solicitante, String titulo, String descripcion,
                            TipoProblema tipoProblema, Equipo equipoAfectado, FactoresPrioridad factores,
                            String contextoPriorizacion, LocalDateTime fechaCreacion) {
        super(secuencia, solicitante, titulo, descripcion, fechaCreacion,
                exigir(factores).getPuntajeTotal(), factores.getHorasLimite());
        if (tipoProblema == null) {
            throw new IllegalArgumentException("La incidencia necesita un tipo de problema");
        }
        if (equipoAfectado == null) {
            throw new IllegalArgumentException("La incidencia necesita un equipo afectado");
        }
        if (factores.getComplejidad() != tipoProblema.getComplejidad()) {
            throw new IllegalArgumentException("La complejidad de los factores (" + factores.getComplejidad()
                    + ") no coincide con la del tipo de problema (" + tipoProblema.getComplejidad() + ")");
        }
        if (factores.getCriticidadDepartamento() != solicitante.getCriticidadDepartamento()) {
            throw new IllegalArgumentException("La criticidad de los factores (" + factores.getCriticidadDepartamento()
                    + ") no coincide con la del departamento del solicitante (" + solicitante.getCriticidadDepartamento() + ")");
        }
        this.tipoProblema = tipoProblema;
        this.equipoAfectado = equipoAfectado;
        this.factores = factores;
        this.contextoPriorizacion = (contextoPriorizacion == null || contextoPriorizacion.isBlank()) ? null : contextoPriorizacion.trim();
    }

    public TicketIncidencia(long secuencia, Solicitante solicitante, String titulo, String descripcion,
                            TipoProblema tipoProblema, Equipo equipoAfectado, FactoresPrioridad factores,
                            String contextoPriorizacion) {
        this(secuencia, solicitante, titulo, descripcion, tipoProblema, equipoAfectado, factores,
                contextoPriorizacion, LocalDateTime.now());
    }

    private static FactoresPrioridad exigir(FactoresPrioridad factores) {
        if (factores == null) {
            throw new IllegalArgumentException("La incidencia necesita los factores de prioridad");
        }
        return factores;
    }

    public TipoProblema getTipoProblema() {
        return tipoProblema;
    }

    public Equipo getEquipoAfectado() {
        return equipoAfectado;
    }

    public FactoresPrioridad getFactores() {
        return factores;
    }

    @Override
    public String getTipoTicket() {
        return "Incidencia";
    }

    @Override
    public String getNombreTipo() {
        return tipoProblema.getNombre();
    }

    @Override
    public Especialidad getEspecialidadRequerida() {
        return tipoProblema.getEspecialidad();
    }

    @Override
    public String getJustificacionPrioridad() {
        StringBuilder texto = new StringBuilder();
        if (contextoPriorizacion != null) {
            texto.append(contextoPriorizacion).append(" | ");
        }
        texto.append(factores.getDetalle());
        if (getNivelEscalamiento() > 0) {
            texto.append(" | Escalado ").append(getNivelEscalamiento()).append(getNivelEscalamiento() == 1 ? " vez" : " veces").append(" por SLA");
        }
        return texto.toString();
    }
	
}
