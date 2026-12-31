package Servicios;

import Estructuras.ListaEnlazada;
import modelo.Auditoria.AccionAuditoria;
import modelo.Claves.ClaveVencimiento;
import modelo.Enums.EstadoTicket;
import modelo.Enums.TipoAccion;
import modelo.Organizacion.RedEscalamiento;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import java.time.Duration;
import java.time.LocalDateTime;

public class ServicioSla {

    private final AlmacenDatos almacen;

    public ServicioSla(AlmacenDatos almacen) {
        if (almacen == null) {
            throw new IllegalArgumentException("El servicio necesita el almacén de datos");
        }
        this.almacen = almacen;
    }

    public ListaEnlazada<Ticket> listarVencidos() {
        return listarVencidos(almacen.ahora());
    }

    public ListaEnlazada<Ticket> listarVencidos(LocalDateTime ahora) {
        ListaEnlazada<Ticket> vencidos = new ListaEnlazada<>();
        for (Ticket ticket : almacen.getIndiceVencimientos().obtenerRango(null, ClaveVencimiento.hastaFecha(ahora))) {
            if (ticket.estaVencido(ahora)) {
                vencidos.agregar(ticket);
            }
        }
        return vencidos;
    }

    public ListaEnlazada<Ticket> listarPorVencer(int horas) {
        return listarPorVencer(horas, almacen.ahora());
    }

    public ListaEnlazada<Ticket> listarPorVencer(int horas, LocalDateTime ahora) {
        if (horas < 1) {
            throw new IllegalArgumentException("Las horas deben ser al menos 1");
        }
        ListaEnlazada<Ticket> resultado = new ListaEnlazada<>();
        ClaveVencimiento desde = ClaveVencimiento.desdeFecha(ahora);
        ClaveVencimiento hasta = ClaveVencimiento.hastaFecha(ahora.plusHours(horas));
        for (Ticket ticket : almacen.getIndiceVencimientos().obtenerRango(desde, hasta)) {
            if (!ticket.estaVencido(ahora)) {
                resultado.agregar(ticket);
            }
        }
        return resultado;
    }

    public int calcularNivelEsperado(Ticket ticket, LocalDateTime ahora) {
        if (!ticket.estaVencido(ahora)) {
            return 0;
        }
        long plazo = Math.max(1, Duration.between(ticket.getFechaCreacion(), ticket.getFechaLimiteResolucion()).toMinutes());
        long atraso = Duration.between(ticket.getFechaLimiteResolucion(), ahora).toMinutes();
        long nivel = 1 + atraso / plazo;
        return (int) Math.min(nivel, almacen.getRedEscalamiento().getNivelMaximo());
    }

    public ListaEnlazada<EventoEscalamiento> revisarYEscalar() {
        return revisarYEscalar(almacen.ahora());
    }

    public ListaEnlazada<EventoEscalamiento> revisarYEscalar(LocalDateTime ahora) {
        RedEscalamiento red = almacen.getRedEscalamiento();
        ListaEnlazada<EventoEscalamiento> eventos = new ListaEnlazada<>();
        for (Ticket ticket : listarVencidos(ahora)) {
            int objetivo = calcularNivelEsperado(ticket, ahora);
            int nivelAnterior = ticket.getNivelEscalamiento();
            int puntajeAnterior = ticket.getPuntajePrioridad();
            while (ticket.getNivelEscalamiento() < objetivo && escalarUnNivel(ticket)) {
            }
            int nivelNuevo = ticket.getNivelEscalamiento();
            if (nivelNuevo == nivelAnterior) {
                continue;
            }
            String nombreNivel = red.getNombreNivel(nivelNuevo);
            almacen.registrar(TipoAccion.ESCALAMIENTO, ticket.getCodigoTicket(), AccionAuditoria.ACTOR_SISTEMA,
                    red.getNombreNivel(nivelAnterior) + " → " + nombreNivel + " | vencido hace "
                            + Duration.between(ticket.getFechaLimiteResolucion(), ahora).toMinutes() + " min | prioridad "
                            + puntajeAnterior + " → " + ticket.getPuntajePrioridad() + " (" + ticket.getNivelPrioridad().getEtiqueta() + ")");
            eventos.agregar(new EventoEscalamiento(ticket, nivelAnterior, nivelNuevo, nombreNivel,
                    puntajeAnterior, ticket.getPuntajePrioridad(), ahora));
        }
        return eventos;
    }

    private boolean escalarUnNivel(Ticket ticket) {
        if (ticket.getEstado() == EstadoTicket.ABIERTO) {
            almacen.getColaGlobal().eliminar(ticket);
            boolean escalado = ticket.escalar();
            almacen.getColaGlobal().encolar(ticket);
            return escalado;
        }
        Asignatario tecnico = ticket.getAsignatario();
        return tecnico != null && tecnico.escalarTicket(ticket);
    }

    public ListaEnlazada<Ticket> listarEnNivelAdministrador() {
        ListaEnlazada<Ticket> resultado = new ListaEnlazada<>();
        int ultimo = almacen.getRedEscalamiento().getNivelMaximo();
        for (Ticket ticket : almacen.getIndiceVencimientos()) {
            if (ticket.getNivelEscalamiento() >= ultimo) {
                resultado.agregar(ticket);
            }
        }
        return resultado;
    }

}
