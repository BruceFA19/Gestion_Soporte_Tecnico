package Servicios;

import Estructuras.ListaEnlazada;
import Estructuras.ResultadoDijkstra;
import Estructuras.RutaVisita;
import modelo.Auditoria.AccionAuditoria;
import modelo.Enums.Especialidad;
import modelo.Enums.EstadoTicket;
import modelo.Enums.TipoAccion;
import modelo.Organizacion.UnidadOrganizativa;
import modelo.Tickets.Incidencia.TicketIncidencia;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import java.time.LocalDateTime;

public class ServicioAsignacion {

    public static final int MINUTOS_POR_TICKET_ACTIVO = 20;
    public static final int PENALIZACION_GENERALISTA = 60;
    public static final int PENALIZACION_SIN_RUTA = 600;
    public static final int CARGA_MAXIMA_POR_DEFECTO = 5;

    private static final String SISTEMA = AccionAuditoria.ACTOR_SISTEMA;

    public static final class Candidato {
        private final Asignatario tecnico;
        private final long minutosTraslado;
        private final boolean sinRuta;
        private final int carga;
        private final int penalizacionEspecialidad;
        private final long costo;

        Candidato(Asignatario tecnico, long minutosTraslado, boolean sinRuta, int carga, int penalizacionEspecialidad) {
            this.tecnico = tecnico;
            this.minutosTraslado = minutosTraslado;
            this.sinRuta = sinRuta;
            this.carga = carga;
            this.penalizacionEspecialidad = penalizacionEspecialidad;
            this.costo = minutosTraslado + (long) carga * MINUTOS_POR_TICKET_ACTIVO + penalizacionEspecialidad;
        }

        public Asignatario getTecnico() {
            return tecnico;
        }

        public long getMinutosTraslado() {
            return minutosTraslado;
        }

        public boolean isSinRuta() {
            return sinRuta;
        }

        public int getCarga() {
            return carga;
        }

        public int getPenalizacionEspecialidad() {
            return penalizacionEspecialidad;
        }

        public long getCosto() {
            return costo;
        }

        public String getDetalle() {
            return tecnico.getNombreCompleto() + ": traslado " + minutosTraslado + " min" + (sinRuta ? " (sin ruta)" : "")
                    + " + carga " + carga + " × " + MINUTOS_POR_TICKET_ACTIVO + " + especialidad " + penalizacionEspecialidad
                    + " = " + costo;
        }

        @Override
        public String toString() {
            return getDetalle();
        }
    }

    private final AlmacenDatos almacen;
    private final int cargaMaxima;

    public ServicioAsignacion(AlmacenDatos almacen) {
        this(almacen, CARGA_MAXIMA_POR_DEFECTO);
    }

    public ServicioAsignacion(AlmacenDatos almacen, int cargaMaxima) {
        if (almacen == null) {
            throw new IllegalArgumentException("El servicio necesita el almacén de datos");
        }
        if (cargaMaxima < 1) {
            throw new IllegalArgumentException("La carga máxima por técnico debe ser al menos 1");
        }
        this.almacen = almacen;
        this.cargaMaxima = cargaMaxima;
    }

    public int getCargaMaxima() {
        return cargaMaxima;
    }

    public String obtenerAgenciaDestino(Ticket ticket) {
        if (ticket instanceof TicketIncidencia) {
            return ((TicketIncidencia) ticket).getEquipoAfectado().getIdAgencia();
        }
        try {
            UnidadOrganizativa agencia = almacen.getOrganigrama().obtenerAgencia(ticket.getSolicitante().getDepartamento().getId());
            return (agencia == null) ? null : agencia.getId();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public ListaEnlazada<Candidato> evaluarCandidatos(Ticket ticket) {
        String destino = obtenerAgenciaDestino(ticket);
        ResultadoDijkstra tabla = (destino != null && almacen.getRedAgencias().existeAgencia(destino))
                ? almacen.getRedAgencias().calcularDesde(destino) : null;

        ListaEnlazada<Candidato> candidatos = new ListaEnlazada<>();
        for (Asignatario tecnico : almacen.listarTecnicos()) {
            if (!tecnico.isActivo() || tecnico.estaBloqueado() || !tecnico.puedeAtender(ticket)
                    || tecnico.getCargaActiva() >= cargaMaxima) {
                continue;
            }
            long traslado;
            boolean sinRuta = false;
            if (destino != null && destino.equals(tecnico.getIdAgenciaBase())) {
                traslado = 0;
            } else {
                traslado = (tabla == null) ? -1 : almacen.getRedAgencias().minutosHasta(tabla, tecnico.getIdAgenciaBase());
                if (traslado < 0) {
                    traslado = PENALIZACION_SIN_RUTA;
                    sinRuta = true;
                }
            }
            int penalizacion = (ticket.getEspecialidadRequerida() != Especialidad.GENERAL
                    && tecnico.getEspecialidad() == Especialidad.GENERAL) ? PENALIZACION_GENERALISTA : 0;
            candidatos.agregar(new Candidato(tecnico, traslado, sinRuta, tecnico.getCargaActiva(), penalizacion));
        }
        candidatos.ordenar((a, b) -> {
            if (a.costo != b.costo) {
                return Long.compare(a.costo, b.costo);
            }
            if (a.carga != b.carga) {
                return Integer.compare(a.carga, b.carga);
            }
            return a.tecnico.getIdUsuario().compareTo(b.tecnico.getIdUsuario());
        });
        return candidatos;
    }

    private Asignatario intentarAsignar(Ticket ticket, LocalDateTime momento, String detalleBase, TipoAccion tipo, String idActor) {
        ListaEnlazada<Candidato> candidatos = evaluarCandidatos(ticket);
        if (candidatos.estaVacia()) {
            return null;
        }
        Candidato elegido = candidatos.obtenerPrimero();
        elegido.tecnico.recibirTicket(ticket, momento);
        almacen.registrar(tipo, ticket.getCodigoTicket(), idActor, detalleBase + elegido.getDetalle());
        return elegido.tecnico;
    }

    public Asignatario asignarOEncolar(Ticket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("El ticket no puede ser nulo");
        }
        if (ticket.getEstado() != EstadoTicket.ABIERTO) {
            throw new IllegalStateException("Solo se asigna un ticket abierto; " + ticket.getCodigoTicket()
                    + " está \"" + ticket.getEstado().getEtiqueta() + "\"");
        }
        if (almacen.getColaGlobal().contiene(ticket)) {
            throw new IllegalStateException("El ticket " + ticket.getCodigoTicket() + " ya está en la cola global");
        }
        Asignatario tecnico = intentarAsignar(ticket, almacen.ahora(), "", TipoAccion.ASIGNACION_AUTOMATICA, SISTEMA);
        if (tecnico == null) {
            almacen.getColaGlobal().encolar(ticket);
            almacen.registrar(TipoAccion.ENCOLADO_EN_ESPERA, ticket.getCodigoTicket(), SISTEMA,
                    "Ningún técnico disponible para " + ticket.getEspecialidadRequerida().getEtiqueta());
        }
        return tecnico;
    }

    public int procesarColaGlobal() {
        if (almacen.getColaGlobal().estaVacia()) {
            return 0;
        }
        int asignados = 0;
        LocalDateTime ahora = almacen.ahora();
        for (Ticket ticket : almacen.getColaGlobal().toListaEnlazada()) {
            Asignatario tecnico = intentarAsignar(ticket, ahora, "Desde la cola global. ", TipoAccion.ASIGNACION_AUTOMATICA,
                    SISTEMA);
            if (tecnico != null) {
                almacen.getColaGlobal().eliminar(ticket);
                asignados++;
            }
        }
        return asignados;
    }

    public ListaEnlazada<Ticket> redistribuirTickets(Asignatario tecnico, String idActor) {
        ListaEnlazada<Ticket> liberados = tecnico.liberarTodos(almacen.ahora());
        ListaEnlazada<Ticket> ordenados = new ListaEnlazada<>();
        for (Ticket ticket : liberados) {
            ordenados.agregar(ticket);
        }
        ordenados.ordenar((a, b) -> b.compareTo(a));
        for (Ticket ticket : ordenados) {
            Asignatario nuevo = intentarAsignar(ticket, almacen.ahora(),
                    "Redistribuido desde " + tecnico.getIdUsuario() + ". ", TipoAccion.REASIGNACION, idActor);
            if (nuevo == null) {
                almacen.getColaGlobal().encolar(ticket);
                almacen.registrar(TipoAccion.ENCOLADO_EN_ESPERA, ticket.getCodigoTicket(), idActor,
                        "Sin técnico disponible tras liberar a " + tecnico.getIdUsuario());
            }
        }
        return liberados;
    }

    public Asignatario reasignar(Ticket ticket, Asignatario destino, String idActor) {
        if (ticket == null || destino == null) {
            throw new IllegalArgumentException("Se necesitan el ticket y el técnico destino");
        }
        if (ticket.getEstado() != EstadoTicket.ASIGNADO || ticket.getAsignatario() == null) {
            throw new IllegalStateException("Solo se reasigna un ticket asignado que aún no se atiende; " + ticket.getCodigoTicket()
                    + " está \"" + ticket.getEstado().getEtiqueta() + "\"");
        }
        Asignatario anterior = ticket.getAsignatario();
        if (anterior.equals(destino)) {
            throw new IllegalArgumentException("El ticket ya está asignado a " + destino.getNombreCompleto());
        }
        if (!destino.isActivo() || destino.estaBloqueado()) {
            throw new IllegalStateException(destino.getNombreCompleto() + " no está disponible (inactivo o con la cuenta bloqueada)");
        }
        if (!destino.puedeAtender(ticket)) {
            throw new IllegalArgumentException(destino.getNombreCompleto() + " (" + destino.getEspecialidad().getEtiqueta()
                    + ") no puede atender " + ticket.getEspecialidadRequerida().getEtiqueta());
        }
        LocalDateTime ahora = almacen.ahora();
        anterior.liberarTicket(ticket, ahora);
        destino.recibirTicket(ticket, ahora);
        almacen.registrar(TipoAccion.REASIGNACION, ticket.getCodigoTicket(), idActor,
                "De " + anterior.getIdUsuario() + " a " + destino.getIdUsuario());
        return anterior;
    }

    public int contarTecnicosDisponibles() {
        int total = 0;
        for (Asignatario tecnico : almacen.listarTecnicos()) {
            if (tecnico.isActivo() && !tecnico.estaBloqueado() && tecnico.getCargaActiva() < cargaMaxima) {
                total++;
            }
        }
        return total;
    }

    public RutaVisita planificarRutaDeVisitas(Asignatario tecnico) {
        ListaEnlazada<String> agencias = new ListaEnlazada<>();
        for (Ticket ticket : tecnico.listarActivos()) {
            String agencia = obtenerAgenciaDestino(ticket);
            if (agencia != null && almacen.getRedAgencias().existeAgencia(agencia) && !agencias.contiene(agencia)) {
                agencias.agregar(agencia);
            }
        }
        if (!almacen.getRedAgencias().existeAgencia(tecnico.getIdAgenciaBase())) {
            throw new IllegalStateException("La agencia base " + tecnico.getIdAgenciaBase() + " no está en la red de agencias");
        }
        return almacen.getRedAgencias().planificarVisitas(tecnico.getIdAgenciaBase(), agencias);
    }

}
