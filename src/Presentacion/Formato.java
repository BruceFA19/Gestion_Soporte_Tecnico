package Presentacion;

import modelo.Tickets.Ticket;
import modelo.Users.Usuario;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Formato {

    static final String SIN_DATO = "—";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT);

    private Formato() {
    }

    static String fecha(LocalDateTime fecha) {
        return (fecha == null) ? SIN_DATO : FECHA.format(fecha);
    }

    static String duracion(long minutos) {
        long positivos = Math.abs(minutos);
        long horas = positivos / 60;
        long resto = positivos % 60;
        if (horas == 0) {
            return resto + " min";
        }
        return (resto == 0) ? horas + " h" : horas + " h " + resto + " min";
    }

    static String prioridad(Ticket ticket) {
        return ticket.getNivelPrioridad().getEtiqueta() + " (" + ticket.getPuntajePrioridad() + " pts)";
    }

    static String plazo(Ticket ticket, LocalDateTime ahora) {
        if (ticket.getEstado().esFinal()) {
            return (ticket.fueResuelto()) ? (ticket.cumplioPlazo() ? "Cumplido" : "Resuelto fuera de plazo") : SIN_DATO;
        }
        if (ticket.fueResuelto()) {
            return ticket.cumplioPlazo() ? "Cumplido" : "Resuelto fuera de plazo";
        }
        long minutos = Duration.between(ahora, ticket.getFechaLimiteResolucion()).toMinutes();
        return (minutos >= 0) ? "Vence en " + duracion(minutos) : "Vencido hace " + duracion(minutos);
    }

    static String nombre(Usuario usuario) {
        return (usuario == null) ? SIN_DATO : usuario.getNombreCompleto();
    }

    static String decimal(double valor) {
        return String.format(Locale.ROOT, "%.1f", valor);
    }
}
