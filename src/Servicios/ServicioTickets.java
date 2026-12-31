package Servicios;

import Estructuras.ListaEnlazada;
import modelo.Catalogo.TipoProblema;
import modelo.Catalogo.TipoServicio;
import modelo.Enums.EstadoTicket;
import modelo.Enums.RolUsuario;
import modelo.Enums.TipoAccion;
import modelo.Organizacion.Equipo;
import modelo.Organizacion.ImpactoFalla;
import modelo.Tickets.Comentario;
import modelo.Tickets.FactoresPrioridad;
import modelo.Tickets.Incidencia.TicketIncidencia;
import modelo.Tickets.Requerimiento.TicketRequerimiento;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import modelo.Users.Solicitante;
import modelo.Users.Usuario;
import java.time.LocalDateTime;
import java.util.Locale;

public class ServicioTickets {

    private final AlmacenDatos almacen;
    private final ServicioAsignacion asignacion;
    private final ServicioDeshacer deshacer;

    public ServicioTickets(AlmacenDatos almacen, ServicioAsignacion asignacion, ServicioDeshacer deshacer) {
        if (almacen == null || asignacion == null || deshacer == null) {
            throw new IllegalArgumentException("El servicio necesita el almacén, la asignación y el deshacer");
        }
        this.almacen = almacen;
        this.asignacion = asignacion;
        this.deshacer = deshacer;
    }

    public TicketIncidencia crearIncidencia(String idSolicitante, String idTipoProblema, String idEquipo,
                                            int bloqueo, String titulo, String descripcion) {
        Solicitante solicitante = exigirSolicitante(idSolicitante);
        TipoProblema tipo = almacen.getCatalogo().obtenerTipoProblema(idTipoProblema);
        if (tipo == null) {
            throw new IllegalArgumentException("No existe el tipo de problema: " + idTipoProblema);
        }
        Equipo equipo = almacen.getInfraestructura().obtenerEquipo(idEquipo);
        if (equipo == null) {
            throw new IllegalArgumentException("No existe el equipo: " + idEquipo);
        }
        ImpactoFalla impacto = almacen.getInfraestructura().analizarFalla(idEquipo);
        FactoresPrioridad factores = new FactoresPrioridad(impacto.getAlcance(), bloqueo,
                solicitante.getCriticidadDepartamento(), tipo.getComplejidad());
        String contexto = equipo.getNombre() + ": " + impacto.getDescripcion();

        LocalDateTime ahora = almacen.ahora();
        TicketIncidencia ticket = new TicketIncidencia(almacen.proximaSecuencia(), solicitante, titulo, descripcion,
                tipo, equipo, factores, contexto, ahora);
        almacen.registrarTicket(ticket);
        almacen.registrar(TipoAccion.CREACION_TICKET, ticket.getCodigoTicket(), solicitante.getIdUsuario(),
                "Incidencia \"" + tipo.getNombre() + "\" | " + ticket.getNivelPrioridad().getEtiqueta()
                        + " (" + ticket.getPuntajePrioridad() + ") | plazo " + factores.getHorasLimite() + " h");
        asignacion.asignarOEncolar(ticket);
        return ticket;
    }

    public TicketRequerimiento crearRequerimiento(String idSolicitante, String idTipoServicio, String titulo, String descripcion) {
        Solicitante solicitante = exigirSolicitante(idSolicitante);
        TipoServicio tipo = almacen.getCatalogo().obtenerTipoServicio(idTipoServicio);
        if (tipo == null) {
            throw new IllegalArgumentException("No existe el tipo de servicio: " + idTipoServicio);
        }
        LocalDateTime ahora = almacen.ahora();
        TicketRequerimiento ticket = new TicketRequerimiento(almacen.proximaSecuencia(), solicitante, titulo, descripcion, tipo, ahora);
        almacen.registrarTicket(ticket);
        almacen.registrar(TipoAccion.CREACION_TICKET, ticket.getCodigoTicket(), solicitante.getIdUsuario(),
                "Requerimiento \"" + tipo.getNombre() + "\" | " + ticket.getNivelPrioridad().getEtiqueta()
                        + " (" + ticket.getPuntajePrioridad() + ") | " + ticket.getEstadoAprobacion());
        asignacion.asignarOEncolar(ticket);
        return ticket;
    }

    public Ticket atenderSiguiente(String idTecnico) {
        Asignatario tecnico = exigirTecnico(idTecnico);
        LocalDateTime ahora = almacen.ahora();
        Ticket ticket = tecnico.iniciarSiguiente(ahora);
        if (ticket == null) {
            return null;
        }
        almacen.registrar(TipoAccion.INICIO_ATENCION, ticket.getCodigoTicket(), idTecnico, "Atención iniciada");
        deshacer.registrar(idTecnico, new RegistroDeshacer(RegistroDeshacer.Tipo.INICIO_ATENCION, ticket.getCodigoTicket(), idTecnico, null, ahora));
        return ticket;
    }

    public void ponerEnEspera(String idTecnico, String codigoTicket, String motivo) {
        Asignatario tecnico = exigirTecnico(idTecnico);
        Ticket ticket = exigirTicketDelTecnico(codigoTicket, tecnico);
        String texto = exigirTexto(motivo, "El motivo de la espera");
        LocalDateTime ahora = almacen.ahora();
        tecnico.ponerEnEspera(ticket, ahora);
        ticket.agregarComentario(new Comentario(idTecnico, tecnico.getNombreCompleto(), "En espera del usuario: " + texto, ahora));
        almacen.registrar(TipoAccion.ESPERA_USUARIO, ticket.getCodigoTicket(), idTecnico, texto);
        deshacer.registrar(idTecnico, new RegistroDeshacer(RegistroDeshacer.Tipo.ESPERA_USUARIO, ticket.getCodigoTicket(), idTecnico, null, ahora));
    }

    public void reanudar(String idTecnico, String codigoTicket) {
        Asignatario tecnico = exigirTecnico(idTecnico);
        Ticket ticket = exigirTicketDelTecnico(codigoTicket, tecnico);
        LocalDateTime ahora = almacen.ahora();
        tecnico.reanudar(ticket, ahora);
        almacen.registrar(TipoAccion.INICIO_ATENCION, ticket.getCodigoTicket(), idTecnico, "Atención reanudada");
        deshacer.registrar(idTecnico, new RegistroDeshacer(RegistroDeshacer.Tipo.REANUDACION, ticket.getCodigoTicket(), idTecnico, null, ahora));
    }

    public void resolver(String idTecnico, String codigoTicket, String solucion) {
        Asignatario tecnico = exigirTecnico(idTecnico);
        Ticket ticket = exigirTicketDelTecnico(codigoTicket, tecnico);
        LocalDateTime ahora = almacen.ahora();
        tecnico.resolver(ticket, solucion, ahora);
        almacen.quitarVencimiento(ticket);
        almacen.registrar(TipoAccion.RESOLUCION, ticket.getCodigoTicket(), idTecnico, ticket.getSolucion());
        deshacer.registrar(idTecnico, new RegistroDeshacer(RegistroDeshacer.Tipo.RESOLUCION, ticket.getCodigoTicket(), idTecnico, null, ahora));
        asignacion.procesarColaGlobal();
    }

    public Ticket resolverEnAtencion(String idTecnico, String solucion) {
        Asignatario tecnico = exigirTecnico(idTecnico);
        Ticket ticket = tecnico.getTicketEnAtencion();
        if (ticket == null) {
            throw new IllegalStateException("No está atendiendo ningún ticket");
        }
        resolver(idTecnico, ticket.getCodigoTicket(), solucion);
        return ticket;
    }

    public void cerrar(String codigoTicket, String idActor) {
        Ticket ticket = exigirTicket(codigoTicket);
        Usuario actor = exigirDuenioOAdministrador(ticket, idActor);
        if (ticket.getEstado() != EstadoTicket.RESUELTO) {
            throw new IllegalStateException("Solo se cierra un ticket resuelto; " + ticket.getCodigoTicket()
                    + " está \"" + ticket.getEstado().getEtiqueta() + "\"");
        }
        ticket.cerrar(almacen.ahora());
        almacen.registrar(TipoAccion.CIERRE, ticket.getCodigoTicket(), actor.getIdUsuario(), "Ticket cerrado");
    }

    public void reabrir(String codigoTicket, String idActor, String motivo) {
        Ticket ticket = exigirTicket(codigoTicket);
        Usuario actor = exigirDuenioOAdministrador(ticket, idActor);
        String texto = exigirTexto(motivo, "El motivo de la reapertura");
        if (ticket.getEstado() != EstadoTicket.RESUELTO) {
            throw new IllegalStateException("Solo se reabre un ticket resuelto; " + ticket.getCodigoTicket()
                    + " está \"" + ticket.getEstado().getEtiqueta() + "\"");
        }
        LocalDateTime ahora = almacen.ahora();
        Asignatario tecnico = ticket.getAsignatario();
        if (tecnico == null) {
            throw new IllegalStateException("El ticket " + ticket.getCodigoTicket() + " no tiene técnico que pueda retomarlo");
        }
        tecnico.reabrirTicket(ticket, ahora);
        almacen.indexarVencimiento(ticket);
        ticket.agregarComentario(new Comentario(actor.getIdUsuario(), actor.getNombreCompleto(), "Reabierto: " + texto, ahora));
        almacen.registrar(TipoAccion.REAPERTURA, ticket.getCodigoTicket(), actor.getIdUsuario(), texto);
    }

    public void cancelar(String codigoTicket, String idActor, String motivo) {
        Ticket ticket = exigirTicket(codigoTicket);
        Usuario actor = exigirDuenioOAdministrador(ticket, idActor);
        String texto = exigirTexto(motivo, "El motivo de la cancelación");
        EstadoTicket estado = ticket.getEstado();
        if (estado == EstadoTicket.EN_PROGRESO) {
            throw new IllegalStateException("El técnico está atendiendo " + ticket.getCodigoTicket()
                    + ": pídale que lo ponga en espera o lo resuelva antes de cancelarlo");
        }
        if (!estado.esActivo()) {
            throw new IllegalStateException("No se cancela un ticket \"" + estado.getEtiqueta() + "\" (" + ticket.getCodigoTicket() + ")");
        }
        LocalDateTime ahora = almacen.ahora();
        ticket.agregarComentario(new Comentario(actor.getIdUsuario(), actor.getNombreCompleto(), "Cancelado: " + texto, ahora));
        retirarDeLasListas(ticket, ahora);
        ticket.cancelar(ahora);
        almacen.quitarVencimiento(ticket);
        almacen.registrar(TipoAccion.CANCELACION, ticket.getCodigoTicket(), actor.getIdUsuario(), texto);
        asignacion.procesarColaGlobal();
    }

    public void agregarComentario(String codigoTicket, String idActor, String texto) {
        Ticket ticket = exigirTicket(codigoTicket);
        Usuario actor = exigirParticipante(ticket, idActor);
        ticket.agregarComentario(new Comentario(actor.getIdUsuario(), actor.getNombreCompleto(), texto, almacen.ahora()));
        almacen.registrar(TipoAccion.COMENTARIO, ticket.getCodigoTicket(), actor.getIdUsuario(), "Comentario agregado");
    }

    public void aprobarRequerimiento(String codigoTicket, String idActor) {
        TicketRequerimiento requerimiento = exigirRequerimiento(codigoTicket);
        Usuario actor = exigirAprobador(requerimiento, idActor);
        Asignatario tecnico = requerimiento.getAsignatario();
        if (tecnico == null) {
            requerimiento.aprobar();
        } else {
            tecnico.aprobarRequerimiento(requerimiento);
        }
        almacen.registrar(TipoAccion.APROBACION_REQUERIMIENTO, requerimiento.getCodigoTicket(), actor.getIdUsuario(), "Requerimiento aprobado");
    }

    public void rechazarRequerimiento(String codigoTicket, String idActor, String motivo) {
        TicketRequerimiento requerimiento = exigirRequerimiento(codigoTicket);
        Usuario actor = exigirAprobador(requerimiento, idActor);
        String texto = exigirTexto(motivo, "El motivo del rechazo");
        LocalDateTime ahora = almacen.ahora();
        Asignatario tecnico = requerimiento.getAsignatario();
        if (tecnico == null) {
            requerimiento.rechazar(texto, ahora);
            almacen.getColaGlobal().eliminar(requerimiento);
        } else {
            tecnico.rechazarRequerimiento(requerimiento, texto, ahora);
        }
        almacen.quitarVencimiento(requerimiento);
        almacen.registrar(TipoAccion.RECHAZO_REQUERIMIENTO, requerimiento.getCodigoTicket(), actor.getIdUsuario(), texto);
        asignacion.procesarColaGlobal();
    }

    public void reasignar(String codigoTicket, String idTecnicoDestino, String idActor) {
        Usuario actor = exigirUsuario(idActor);
        if (actor.getRol() != RolUsuario.ADMINISTRADOR) {
            throw new SecurityException("Solo el administrador puede reasignar tickets");
        }
        Ticket ticket = exigirTicket(codigoTicket);
        Asignatario destino = exigirTecnico(idTecnicoDestino);
        Asignatario anterior = asignacion.reasignar(ticket, destino, idActor);
        deshacer.registrar(idActor, new RegistroDeshacer(RegistroDeshacer.Tipo.REASIGNACION, ticket.getCodigoTicket(),
                destino.getIdUsuario(), anterior.getIdUsuario(), almacen.ahora()));
    }

    public Ticket buscarPorCodigo(String codigo) {
        return almacen.buscarTicket(codigo);
    }

    public ListaEnlazada<Ticket> buscarPorRango(String codigoDesde, String codigoHasta) {
        long desde = Ticket.extraerSecuencia(codigoDesde);
        long hasta = Ticket.extraerSecuencia(codigoHasta);
        if (desde < 0 || hasta < 0) {
            throw new IllegalArgumentException("Los códigos del rango no son válidos (formato TCK-001)");
        }
        return almacen.listarTicketsEntre(desde, hasta);
    }

    public ListaEnlazada<Ticket> buscarPorTexto(String texto) {
        ListaEnlazada<Ticket> resultado = new ListaEnlazada<>();
        if (texto == null || texto.isBlank()) {
            return resultado;
        }
        String buscado = texto.trim().toLowerCase(Locale.ROOT);
        for (Ticket ticket : almacen.listarTicketsPorCodigo()) {
            String contenido = (ticket.getCodigoTicket() + " " + ticket.getTitulo() + " " + ticket.getDescripcion() + " "
                    + ticket.getSolicitante().getNombreCompleto()).toLowerCase(Locale.ROOT);
            if (contenido.contains(buscado)) {
                resultado.agregar(ticket);
            }
        }
        return resultado;
    }

    public ListaEnlazada<Ticket> listarTodos() {
        return almacen.listarTicketsPorCodigo();
    }

    public ListaEnlazada<Ticket> listarRecientes(int cantidad) {
        ListaEnlazada<Ticket> resultado = new ListaEnlazada<>();
        for (Ticket ticket : almacen.listarTicketsPorCodigoDescendente()) {
            if (resultado.getTamanio() >= cantidad) {
                break;
            }
            resultado.agregar(ticket);
        }
        return resultado;
    }

    public ListaEnlazada<Ticket> listarPorEstado(EstadoTicket estado) {
        ListaEnlazada<Ticket> resultado = new ListaEnlazada<>();
        for (Ticket ticket : almacen.listarTicketsPorCodigo()) {
            if (ticket.getEstado() == estado) {
                resultado.agregar(ticket);
            }
        }
        return resultado;
    }

    public ListaEnlazada<Ticket> listarDeSolicitante(String idSolicitante) {
        ListaEnlazada<Ticket> resultado = new ListaEnlazada<>();
        for (Ticket ticket : almacen.listarTicketsPorCodigo()) {
            if (ticket.getSolicitante().getIdUsuario().equals(idSolicitante)) {
                resultado.agregar(ticket);
            }
        }
        return resultado;
    }

    public ListaEnlazada<Ticket> listarActivosDeTecnico(String idTecnico) {
        return exigirTecnico(idTecnico).listarActivos();
    }

    public ListaEnlazada<Ticket> listarResueltosDeTecnico(String idTecnico) {
        return exigirTecnico(idTecnico).listarResueltos();
    }

    public ListaEnlazada<Ticket> listarPendientesDeAprobacion() {
        ListaEnlazada<Ticket> resultado = new ListaEnlazada<>();
        for (Ticket ticket : almacen.listarTicketsPorCodigo()) {
            if (ticket.requiereAprobacionPendiente()) {
                resultado.agregar(ticket);
            }
        }
        return resultado;
    }

    public ListaEnlazada<Ticket> listarColaGlobal() {
        return almacen.listarColaGlobal();
    }

    private void retirarDeLasListas(Ticket ticket, LocalDateTime ahora) {
        if (ticket.getEstado() == EstadoTicket.ABIERTO) {
            almacen.getColaGlobal().eliminar(ticket);
        } else {
            ticket.getAsignatario().liberarTicket(ticket, ahora);
        }
    }

    private Usuario exigirUsuario(String idUsuario) {
        Usuario usuario = almacen.buscarUsuario(idUsuario);
        if (usuario == null) {
            throw new IllegalArgumentException("No existe el usuario: " + idUsuario);
        }
        return usuario;
    }

    private Solicitante exigirSolicitante(String idUsuario) {
        Usuario usuario = exigirUsuario(idUsuario);
        if (!(usuario instanceof Solicitante)) {
            throw new SecurityException("Solo un solicitante puede crear tickets");
        }
        return (Solicitante) usuario;
    }

    private Asignatario exigirTecnico(String idUsuario) {
        Usuario usuario = exigirUsuario(idUsuario);
        if (!(usuario instanceof Asignatario)) {
            throw new SecurityException("El usuario " + idUsuario + " no es un técnico de soporte");
        }
        return (Asignatario) usuario;
    }

    private Ticket exigirTicket(String codigo) {
        Ticket ticket = almacen.buscarTicket(codigo);
        if (ticket == null) {
            throw new IllegalArgumentException("No existe el ticket: " + codigo);
        }
        return ticket;
    }

    private Ticket exigirTicketDelTecnico(String codigo, Asignatario tecnico) {
        Ticket ticket = exigirTicket(codigo);
        if (ticket.getAsignatario() != tecnico) {
            throw new SecurityException("El ticket " + ticket.getCodigoTicket() + " no está asignado a " + tecnico.getNombreCompleto());
        }
        return ticket;
    }

    private TicketRequerimiento exigirRequerimiento(String codigo) {
        Ticket ticket = exigirTicket(codigo);
        if (!(ticket instanceof TicketRequerimiento)) {
            throw new IllegalArgumentException("El ticket " + ticket.getCodigoTicket() + " es una incidencia, no un requerimiento");
        }
        return (TicketRequerimiento) ticket;
    }

    private Usuario exigirDuenioOAdministrador(Ticket ticket, String idActor) {
        Usuario actor = exigirUsuario(idActor);
        boolean esDuenio = ticket.getSolicitante().getIdUsuario().equals(actor.getIdUsuario());
        if (!esDuenio && actor.getRol() != RolUsuario.ADMINISTRADOR) {
            throw new SecurityException("Solo el solicitante del ticket o un administrador pueden hacer esto");
        }
        return actor;
    }

    private Usuario exigirParticipante(Ticket ticket, String idActor) {
        Usuario actor = exigirUsuario(idActor);
        boolean esDuenio = ticket.getSolicitante().getIdUsuario().equals(actor.getIdUsuario());
        boolean esTecnico = ticket.getAsignatario() != null && ticket.getAsignatario().getIdUsuario().equals(actor.getIdUsuario());
        if (!esDuenio && !esTecnico && actor.getRol() != RolUsuario.ADMINISTRADOR) {
            throw new SecurityException("No participa en el ticket " + ticket.getCodigoTicket());
        }
        return actor;
    }

    private Usuario exigirAprobador(Ticket ticket, String idActor) {
        Usuario actor = exigirUsuario(idActor);
        boolean esTecnico = ticket.getAsignatario() != null && ticket.getAsignatario().getIdUsuario().equals(actor.getIdUsuario());
        if (!esTecnico && actor.getRol() != RolUsuario.ADMINISTRADOR) {
            throw new SecurityException("Solo el administrador o el técnico asignado pueden aprobar o rechazar requerimientos");
        }
        return actor;
    }

    private static String exigirTexto(String texto, String nombreCampo) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(nombreCampo + " no puede estar vacío");
        }
        return texto.trim();
    }

}
