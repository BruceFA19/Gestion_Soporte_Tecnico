package Servicios;

import modelo.Tickets.Ticket;
import java.time.LocalDateTime;

public final class EventoEscalamiento {

    private final Ticket ticket;
    private final int nivelAnterior;
    private final int nivelNuevo;
    private final String nombreNivelNuevo;
    private final int puntajeAnterior;
    private final int puntajeNuevo;
    private final LocalDateTime fecha;

    EventoEscalamiento(Ticket ticket, int nivelAnterior, int nivelNuevo, String nombreNivelNuevo,
                       int puntajeAnterior, int puntajeNuevo, LocalDateTime fecha) {
        this.ticket = ticket;
        this.nivelAnterior = nivelAnterior;
        this.nivelNuevo = nivelNuevo;
        this.nombreNivelNuevo = nombreNivelNuevo;
        this.puntajeAnterior = puntajeAnterior;
        this.puntajeNuevo = puntajeNuevo;
        this.fecha = fecha;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public int getNivelAnterior() {
        return nivelAnterior;
    }

    public int getNivelNuevo() {
        return nivelNuevo;
    }

    public String getNombreNivelNuevo() {
        return nombreNivelNuevo;
    }

    public int getPuntajeAnterior() {
        return puntajeAnterior;
    }

    public int getPuntajeNuevo() {
        return puntajeNuevo;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    @Override
    public String toString() {
        return ticket.getCodigoTicket() + " escalado a " + nombreNivelNuevo
                + " (prioridad " + puntajeAnterior + " → " + puntajeNuevo + ")";
    }

}
