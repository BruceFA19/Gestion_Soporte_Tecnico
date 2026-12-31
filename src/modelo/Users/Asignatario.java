package modelo.Users;

import Estructuras.ArbolAVL;
import Estructuras.ListaEnlazada;
import modelo.Claves.ClavePrioridad;
import modelo.Enums.Especialidad;
import modelo.Enums.EstadoTicket;
import modelo.Enums.RolUsuario;
import modelo.Tickets.Ticket;
import modelo.Tickets.Requerimiento.TicketRequerimiento;
import java.time.LocalDateTime;

public class Asignatario extends Usuario {

	private static final long serialVersionUID = 1L;

    private Especialidad especialidad;
    private String idAgenciaBase;
    private boolean activo;

    private final ArbolAVL<ClavePrioridad, Ticket> porAtender;
    private final ListaEnlazada<Ticket> pendientesAprobacion;
    private final ListaEnlazada<Ticket> enCurso;
    private final ListaEnlazada<Ticket> resueltos;

    public Asignatario(String idUsuario, String nombre, String apellido, String cedula, String usuarioRedBancaria,
                       String contrasenaPlana, Especialidad especialidad, String idAgenciaBase) {
        super(idUsuario, nombre, apellido, cedula, usuarioRedBancaria, contrasenaPlana, RolUsuario.ASIGNATARIO);
        this.especialidad = validarEspecialidad(especialidad);
        this.idAgenciaBase = validarAgencia(idAgenciaBase);
        this.activo = true;
        this.porAtender = new ArbolAVL<>();
        this.pendientesAprobacion = new ListaEnlazada<>();
        this.enCurso = new ListaEnlazada<>();
        this.resueltos = new ListaEnlazada<>();
    }

    private static Especialidad validarEspecialidad(Especialidad especialidad) {
        if (especialidad == null) {
            throw new IllegalArgumentException("El técnico necesita una especialidad");
        }
        return especialidad;
    }

    private static String validarAgencia(String idAgenciaBase) {
        if (idAgenciaBase == null || idAgenciaBase.isBlank()) {
            throw new IllegalArgumentException("El técnico necesita una agencia base");
        }
        return idAgenciaBase;
    }

    public Especialidad getEspecialidad() {
        return especialidad;
    }

    public void setEspecialidad(Especialidad especialidad) {
        this.especialidad = validarEspecialidad(especialidad);
    }

    public String getIdAgenciaBase() {
        return idAgenciaBase;
    }

    public void setIdAgenciaBase(String idAgenciaBase) {
        this.idAgenciaBase = validarAgencia(idAgenciaBase);
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public boolean puedeAtender(Ticket ticket) {
        return especialidad.puedeAtender(ticket.getEspecialidadRequerida());
    }

    public void recibirTicket(Ticket ticket, LocalDateTime momento) {
        if (ticket == null) {
            throw new IllegalArgumentException("El ticket no puede ser nulo");
        }
        ticket.asignarA(this, momento);
        if (ticket.requiereAprobacionPendiente()) {
            pendientesAprobacion.agregar(ticket);
        } else {
            porAtender.insertar(ticket.getClavePrioridad(), ticket);
        }
    }

    public void recibirTicket(Ticket ticket) {
        recibirTicket(ticket, LocalDateTime.now());
    }

    public boolean liberarTicket(Ticket ticket, LocalDateTime momento) {
        if (ticket == null || !contieneTicket(ticket)) {
            return false;
        }
        ticket.liberar(momento);
        quitarDeEstructuras(ticket);
        return true;
    }

    public boolean liberarTicket(Ticket ticket) {
        return liberarTicket(ticket, LocalDateTime.now());
    }

    public ListaEnlazada<Ticket> liberarTodos(LocalDateTime momento) {
        ListaEnlazada<Ticket> liberados = new ListaEnlazada<>();
        for (Ticket ticket : listarActivos()) {
            if (liberarTicket(ticket, momento)) {
                liberados.agregar(ticket);
            }
        }
        return liberados;
    }

    public boolean contieneTicket(Ticket ticket) {
        return estaEnPorAtender(ticket) || pendientesAprobacion.contiene(ticket) || enCurso.contiene(ticket);
    }

    private boolean estaEnPorAtender(Ticket ticket) {
        Ticket guardado = porAtender.buscar(ticket.getClavePrioridad());
        return guardado != null && guardado.equals(ticket);
    }

    private void quitarDeEstructuras(Ticket ticket) {
        if (estaEnPorAtender(ticket)) {
            porAtender.eliminar(ticket.getClavePrioridad());
        } else if (!pendientesAprobacion.eliminarDato(ticket)) {
            enCurso.eliminarDato(ticket);
        }
    }

    public Ticket iniciarSiguiente(LocalDateTime momento) {
        Ticket enAtencion = getTicketEnAtencion();
        if (enAtencion != null) {
            throw new IllegalStateException("Ya está atendiendo el ticket " + enAtencion.getCodigoTicket()
                    + ". Resuélvalo o póngalo en espera antes de tomar otro");
        }
        Ticket siguiente = porAtender.obtenerMinimo();
        if (siguiente == null) {
            return null;
        }
        siguiente.iniciarAtencion(momento);
        porAtender.eliminarMinimo();
        enCurso.agregar(siguiente);
        return siguiente;
    }

    public Ticket iniciarSiguiente() {
        return iniciarSiguiente(LocalDateTime.now());
    }

    public Ticket obtenerSiguiente() {
        return porAtender.obtenerMinimo();
    }

    public Ticket getTicketEnAtencion() {
        for (Ticket ticket : enCurso) {
            if (ticket.getEstado() == EstadoTicket.EN_PROGRESO) {
                return ticket;
            }
        }
        return null;
    }

    public void ponerEnEspera(Ticket ticket, LocalDateTime momento) {
        exigirEnCurso(ticket);
        ticket.ponerEnEsperaUsuario(momento);
    }

    public void reanudar(Ticket ticket, LocalDateTime momento) {
        exigirEnCurso(ticket);
        Ticket enAtencion = getTicketEnAtencion();
        if (enAtencion != null) {
            throw new IllegalStateException("Ya está atendiendo el ticket " + enAtencion.getCodigoTicket());
        }
        ticket.reanudar(momento);
    }

    public void resolver(Ticket ticket, String solucion, LocalDateTime momento) {
        exigirEnCurso(ticket);
        ticket.resolver(solucion, momento);
        enCurso.eliminarDato(ticket);
        resueltos.agregar(ticket);
    }

    public Ticket resolverTicketEnAtencion(String solucion, LocalDateTime momento) {
        Ticket enAtencion = getTicketEnAtencion();
        if (enAtencion == null) {
            throw new IllegalStateException("No está atendiendo ningún ticket");
        }
        resolver(enAtencion, solucion, momento);
        return enAtencion;
    }

    public void reabrirTicket(Ticket ticket, LocalDateTime momento) {
        if (ticket == null || !resueltos.contiene(ticket)) {
            throw new IllegalStateException("El ticket no fue resuelto por este técnico");
        }
        Ticket enAtencion = getTicketEnAtencion();
        if (enAtencion != null) {
            throw new IllegalStateException("Ya está atendiendo el ticket " + enAtencion.getCodigoTicket()
                    + ". Resuélvalo o póngalo en espera antes de reabrir otro");
        }
        ticket.reabrir(momento);
        resueltos.eliminarDato(ticket);
        enCurso.agregar(ticket);
    }

    private void exigirEnCurso(Ticket ticket) {
        if (ticket == null || !enCurso.contiene(ticket)) {
            throw new IllegalStateException("El ticket no está en atención por este técnico");
        }
    }

    public void aprobarRequerimiento(TicketRequerimiento requerimiento) {
        exigirPendiente(requerimiento);
        requerimiento.aprobar();
        pendientesAprobacion.eliminarDato(requerimiento);
        porAtender.insertar(requerimiento.getClavePrioridad(), requerimiento);
    }

    public void rechazarRequerimiento(TicketRequerimiento requerimiento, String motivo, LocalDateTime momento) {
        exigirPendiente(requerimiento);
        requerimiento.rechazar(motivo, momento);
        pendientesAprobacion.eliminarDato(requerimiento);
    }

    private void exigirPendiente(TicketRequerimiento requerimiento) {
        if (requerimiento == null || !pendientesAprobacion.contiene(requerimiento)) {
            throw new IllegalStateException("El requerimiento no está pendiente de aprobación de este técnico");
        }
    }

    public boolean escalarTicket(Ticket ticket) {
        if (ticket == null || !contieneTicket(ticket)) {
            return false;
        }
        boolean estabaEnArbol = estaEnPorAtender(ticket);
        ClavePrioridad claveAnterior = ticket.getClavePrioridad();
        if (!ticket.escalar()) {
            return false;
        }
        if (estabaEnArbol) {
            porAtender.eliminar(claveAnterior);
            porAtender.insertar(ticket.getClavePrioridad(), ticket);
        }
        return true;
    }

    public int getCargaActiva() {
        return porAtender.getTamanio() + pendientesAprobacion.getTamanio() + enCurso.getTamanio();
    }

    public int getCantidadPorAtender() {
        return porAtender.getTamanio();
    }

    public ListaEnlazada<Ticket> listarPorAtender() {
        return porAtender.aLista();
    }

    public ListaEnlazada<Ticket> listarPendientesAprobacion() {
        return copiar(pendientesAprobacion);
    }

    public ListaEnlazada<Ticket> listarEnCurso() {
        return copiar(enCurso);
    }

    public ListaEnlazada<Ticket> listarActivos() {
        ListaEnlazada<Ticket> todos = new ListaEnlazada<>();
        for (Ticket ticket : enCurso) {
            todos.agregar(ticket);
        }
        for (Ticket ticket : porAtender) {
            todos.agregar(ticket);
        }
        for (Ticket ticket : pendientesAprobacion) {
            todos.agregar(ticket);
        }
        return todos;
    }

    public ListaEnlazada<Ticket> listarResueltos() {
        return copiar(resueltos);
    }

    public int getCantidadResueltos() {
        return resueltos.getTamanio();
    }

    private ListaEnlazada<Ticket> copiar(ListaEnlazada<Ticket> original) {
        ListaEnlazada<Ticket> copia = new ListaEnlazada<>();
        for (Ticket ticket : original) {
            copia.agregar(ticket);
        }
        return copia;
    }
	
}
