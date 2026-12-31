package Servicios;

import Estructuras.ArbolAVL;
import Estructuras.ColaPrioridad;
import Estructuras.ListaEnlazada;
import Estructuras.Pila;
import Estructuras.TablaHash;
import modelo.Auditoria.AccionAuditoria;
import modelo.Catalogo.Catalogo;
import modelo.Claves.ClaveVencimiento;
import modelo.Enums.EstadoTicket;
import modelo.Enums.TipoAccion;
import modelo.Organizacion.Infraestructura;
import modelo.Organizacion.Organigrama;
import modelo.Organizacion.RedAgencias;
import modelo.Organizacion.RedEscalamiento;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import modelo.Users.Usuario;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.function.Supplier;

public class AlmacenDatos implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Organigrama organigrama;
    private final Infraestructura infraestructura;
    private final Catalogo catalogo;
    private final RedAgencias redAgencias;
    private final RedEscalamiento redEscalamiento;
    private final ListaEnlazada<Usuario> usuarios;
    private final ListaEnlazada<Ticket> tickets;
    private final ListaEnlazada<AccionAuditoria> auditoria;
    private long ultimaSecuencia;

    private transient TablaHash<String, Usuario> usuariosPorId;
    private transient TablaHash<String, Usuario> usuariosPorUsuarioRed;
    private transient TablaHash<String, Ticket> ticketsPorCodigo;
    private transient ArbolAVL<Long, Ticket> indiceCodigos;
    private transient ArbolAVL<ClaveVencimiento, Ticket> indiceVencimientos;
    private transient ColaPrioridad<Ticket> colaGlobal;
    private transient TablaHash<String, Pila<RegistroDeshacer>> historialDeshacer;
    private transient Supplier<LocalDateTime> reloj;
    private transient int cambiosPendientes;

    public AlmacenDatos(String idBanco, String nombreBanco) {
        this.organigrama = new Organigrama(idBanco, nombreBanco);
        this.infraestructura = new Infraestructura();
        this.catalogo = new Catalogo();
        this.redAgencias = new RedAgencias();
        this.redEscalamiento = new RedEscalamiento();
        this.usuarios = new ListaEnlazada<>();
        this.tickets = new ListaEnlazada<>();
        this.auditoria = new ListaEnlazada<>();
        this.ultimaSecuencia = 0;
        iniciarIndices();
    }

    private void iniciarIndices() {
        usuariosPorId = new TablaHash<>();
        usuariosPorUsuarioRed = new TablaHash<>();
        ticketsPorCodigo = new TablaHash<>();
        indiceCodigos = new ArbolAVL<>();
        indiceVencimientos = new ArbolAVL<>();
        colaGlobal = new ColaPrioridad<>();
        historialDeshacer = new TablaHash<>();
        reloj = LocalDateTime::now;
        cambiosPendientes = 0;
    }

    private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
        entrada.defaultReadObject();
        iniciarIndices();
        for (Usuario usuario : usuarios) {
            indexarUsuario(usuario);
        }
        for (Ticket ticket : tickets) {
            indexarTicket(ticket);
            if (ticket.getSecuencia() > ultimaSecuencia) {
                ultimaSecuencia = ticket.getSecuencia();
            }
            if (ticket.getEstado() == EstadoTicket.ABIERTO) {
                colaGlobal.encolar(ticket);
            }
        }
    }

    public Organigrama getOrganigrama() {
        return organigrama;
    }

    public Infraestructura getInfraestructura() {
        return infraestructura;
    }

    public Catalogo getCatalogo() {
        return catalogo;
    }

    public RedAgencias getRedAgencias() {
        return redAgencias;
    }

    public RedEscalamiento getRedEscalamiento() {
        return redEscalamiento;
    }

    public LocalDateTime ahora() {
        return reloj.get();
    }

    public void setReloj(Supplier<LocalDateTime> nuevoReloj) {
        this.reloj = (nuevoReloj == null) ? LocalDateTime::now : nuevoReloj;
    }

    private static String claveRed(String usuarioRed) {
        return usuarioRed.trim().toLowerCase(Locale.ROOT);
    }

    private void indexarUsuario(Usuario usuario) {
        usuariosPorId.insertar(usuario.getIdUsuario(), usuario);
        usuariosPorUsuarioRed.insertar(claveRed(usuario.getUsuarioRedBancaria()), usuario);
    }

    public Usuario buscarUsuario(String idUsuario) {
        return (idUsuario == null) ? null : usuariosPorId.obtener(idUsuario);
    }

    public Usuario buscarUsuarioPorRed(String usuarioRed) {
        return (usuarioRed == null || usuarioRed.isBlank()) ? null : usuariosPorUsuarioRed.obtener(claveRed(usuarioRed));
    }

    public Usuario buscarUsuarioPorCedula(String cedula) {
        if (cedula == null) {
            return null;
        }
        for (Usuario usuario : usuarios) {
            if (usuario.getCedula().equals(cedula.trim())) {
                return usuario;
            }
        }
        return null;
    }

    public int getCantidadUsuarios() {
        return usuarios.getTamanio();
    }

    public ListaEnlazada<Usuario> listarUsuarios() {
        return copiar(usuarios);
    }

    public ListaEnlazada<Asignatario> listarTecnicos() {
        ListaEnlazada<Asignatario> tecnicos = new ListaEnlazada<>();
        for (Usuario usuario : usuarios) {
            if (usuario instanceof Asignatario) {
                tecnicos.agregar((Asignatario) usuario);
            }
        }
        return tecnicos;
    }

    void agregarUsuario(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario no puede ser nulo");
        }
        if (usuariosPorId.contiene(usuario.getIdUsuario())) {
            throw new IllegalArgumentException("Ya existe un usuario con el identificador " + usuario.getIdUsuario());
        }
        if (buscarUsuarioPorRed(usuario.getUsuarioRedBancaria()) != null) {
            throw new IllegalArgumentException("El usuario de red \"" + usuario.getUsuarioRedBancaria() + "\" ya está en uso");
        }
        if (buscarUsuarioPorCedula(usuario.getCedula()) != null) {
            throw new IllegalArgumentException("Ya existe un usuario con la cédula " + usuario.getCedula());
        }
        usuarios.agregar(usuario);
        indexarUsuario(usuario);
        cambiosPendientes++;
    }

    boolean quitarUsuario(Usuario usuario) {
        if (usuario == null || !usuarios.eliminarDato(usuario)) {
            return false;
        }
        usuariosPorId.eliminar(usuario.getIdUsuario());
        usuariosPorUsuarioRed.eliminar(claveRed(usuario.getUsuarioRedBancaria()));
        cambiosPendientes++;
        return true;
    }

    void actualizarDatosUsuario(Usuario usuario, String nombre, String apellido, String cedula, String usuarioRed) {
        if (usuario == null || usuariosPorId.obtener(usuario.getIdUsuario()) != usuario) {
            throw new IllegalArgumentException("El usuario no está registrado");
        }
        if (usuarioRed != null && !usuarioRed.isBlank()) {
            Usuario otro = buscarUsuarioPorRed(usuarioRed);
            if (otro != null && otro != usuario) {
                throw new IllegalArgumentException("El usuario de red \"" + usuarioRed.trim() + "\" ya está en uso");
            }
        }
        if (cedula != null && !cedula.isBlank()) {
            Usuario otro = buscarUsuarioPorCedula(cedula);
            if (otro != null && otro != usuario) {
                throw new IllegalArgumentException("Ya existe un usuario con la cédula " + cedula.trim());
            }
        }
        String redAnterior = claveRed(usuario.getUsuarioRedBancaria());
        usuario.actualizarDatos(nombre, apellido, cedula, usuarioRed);
        if (!redAnterior.equals(claveRed(usuario.getUsuarioRedBancaria()))) {
            usuariosPorUsuarioRed.eliminar(redAnterior);
            usuariosPorUsuarioRed.insertar(claveRed(usuario.getUsuarioRedBancaria()), usuario);
        }
        cambiosPendientes++;
    }

    private void indexarTicket(Ticket ticket) {
        ticketsPorCodigo.insertar(ticket.getCodigoTicket(), ticket);
        indiceCodigos.insertar(ticket.getSecuencia(), ticket);
        if (ticket.getEstado().esActivo()) {
            indiceVencimientos.insertar(ticket.getClaveVencimiento(), ticket);
        }
    }

    long proximaSecuencia() {
        return ultimaSecuencia + 1;
    }

    void registrarTicket(Ticket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("El ticket no puede ser nulo");
        }
        if (ticketsPorCodigo.contiene(ticket.getCodigoTicket())) {
            throw new IllegalArgumentException("Ya existe el ticket " + ticket.getCodigoTicket());
        }
        if (ticket.getSecuencia() <= ultimaSecuencia) {
            throw new IllegalArgumentException("La secuencia " + ticket.getSecuencia() + " debe ser mayor que la última usada ("
                    + ultimaSecuencia + ")");
        }
        tickets.agregar(ticket);
        indexarTicket(ticket);
        ultimaSecuencia = ticket.getSecuencia();
        cambiosPendientes++;
    }

    public Ticket buscarTicket(String codigo) {
        long secuencia = Ticket.extraerSecuencia(codigo);
        return (secuencia < 0) ? null : ticketsPorCodigo.obtener(Ticket.formatearCodigo(secuencia));
    }

    public int getCantidadTickets() {
        return tickets.getTamanio();
    }

    public ListaEnlazada<Ticket> listarTickets() {
        return copiar(tickets);
    }

    public ListaEnlazada<Ticket> listarTicketsPorCodigo() {
        return indiceCodigos.aLista();
    }

    public ListaEnlazada<Ticket> listarTicketsPorCodigoDescendente() {
        return indiceCodigos.aListaDescendente();
    }

    public ListaEnlazada<Ticket> listarTicketsEntre(long secuenciaDesde, long secuenciaHasta) {
        return indiceCodigos.obtenerRango(secuenciaDesde, secuenciaHasta);
    }

    void indexarVencimiento(Ticket ticket) {
        indiceVencimientos.insertar(ticket.getClaveVencimiento(), ticket);
    }

    void quitarVencimiento(Ticket ticket) {
        indiceVencimientos.eliminar(ticket.getClaveVencimiento());
    }

    ArbolAVL<ClaveVencimiento, Ticket> getIndiceVencimientos() {
        return indiceVencimientos;
    }

    ColaPrioridad<Ticket> getColaGlobal() {
        return colaGlobal;
    }

    public ListaEnlazada<Ticket> listarColaGlobal() {
        return colaGlobal.toListaEnlazada();
    }

    public int getCantidadEnColaGlobal() {
        return colaGlobal.getTamanio();
    }

    void registrar(TipoAccion tipo, String codigoTicket, String idUsuario, String detalle) {
        auditoria.agregar(new AccionAuditoria(tipo, codigoTicket, idUsuario, detalle, ahora()));
        cambiosPendientes++;
    }

    public ListaEnlazada<AccionAuditoria> listarAuditoria() {
        return copiar(auditoria);
    }

    public ListaEnlazada<AccionAuditoria> listarAuditoriaDeTicket(String codigoTicket) {
        ListaEnlazada<AccionAuditoria> resultado = new ListaEnlazada<>();
        long secuencia = Ticket.extraerSecuencia(codigoTicket);
        if (secuencia < 0) {
            return resultado;
        }
        String codigo = Ticket.formatearCodigo(secuencia);
        for (AccionAuditoria accion : auditoria) {
            if (codigo.equals(accion.getCodigoTicket())) {
                resultado.agregar(accion);
            }
        }
        return resultado;
    }

    public int getCantidadAcciones() {
        return auditoria.getTamanio();
    }

    Pila<RegistroDeshacer> historialDe(String idUsuario) {
        Pila<RegistroDeshacer> pila = historialDeshacer.obtener(idUsuario);
        if (pila == null) {
            pila = new Pila<>();
            historialDeshacer.insertar(idUsuario, pila);
        }
        return pila;
    }

    public boolean hayCambiosSinGuardar() {
        return cambiosPendientes > 0;
    }

    void marcarGuardado() {
        cambiosPendientes = 0;
    }

    public ListaEnlazada<String> verificarIntegridad() {
        ListaEnlazada<String> problemas = new ListaEnlazada<>();
        if (!indiceCodigos.esValido()) {
            problemas.agregar("El índice AVL de códigos no es válido");
        }
        if (!indiceVencimientos.esValido()) {
            problemas.agregar("El índice AVL de vencimientos no es válido");
        }
        if (ticketsPorCodigo.getTamanio() != tickets.getTamanio() || indiceCodigos.getTamanio() != tickets.getTamanio()) {
            problemas.agregar("Los índices por código tienen " + ticketsPorCodigo.getTamanio() + " y " + indiceCodigos.getTamanio()
                    + " tickets, pero hay " + tickets.getTamanio());
        }
        if (usuariosPorId.getTamanio() != usuarios.getTamanio() || usuariosPorUsuarioRed.getTamanio() != usuarios.getTamanio()) {
            problemas.agregar("Los índices de usuarios no coinciden con la lista de usuarios");
        }

        int activos = 0;
        int abiertos = 0;
        long mayorSecuencia = 0;
        for (Ticket ticket : tickets) {
            String codigo = ticket.getCodigoTicket();
            EstadoTicket estado = ticket.getEstado();
            mayorSecuencia = Math.max(mayorSecuencia, ticket.getSecuencia());
            if (ticketsPorCodigo.obtener(codigo) != ticket || indiceCodigos.buscar(ticket.getSecuencia()) != ticket) {
                problemas.agregar(codigo + ": no está bien indexado por código");
            }
            boolean enVencimientos = indiceVencimientos.buscar(ticket.getClaveVencimiento()) == ticket;
            if (estado.esActivo() != enVencimientos) {
                problemas.agregar(codigo + ": " + (estado.esActivo() ? "en trámite pero falta en" : "finalizado pero sigue en")
                        + " el índice de vencimientos");
            }
            if (estado.esActivo()) {
                activos++;
            }
            Asignatario tecnico = ticket.getAsignatario();
            if (estado == EstadoTicket.ABIERTO) {
                abiertos++;
                if (tecnico != null) {
                    problemas.agregar(codigo + ": está abierto pero tiene técnico");
                }
                if (!colaGlobal.contiene(ticket)) {
                    problemas.agregar(codigo + ": está abierto pero no está en la cola global");
                }
            } else if (estado == EstadoTicket.ASIGNADO || estado == EstadoTicket.EN_PROGRESO || estado == EstadoTicket.EN_ESPERA_USUARIO) {
                if (tecnico == null) {
                    problemas.agregar(codigo + ": está \"" + estado.getEtiqueta() + "\" pero no tiene técnico");
                } else {
                    if (usuariosPorId.obtener(tecnico.getIdUsuario()) != tecnico) {
                        problemas.agregar(codigo + ": su técnico " + tecnico.getIdUsuario() + " ya no está registrado");
                    }
                    if (!tecnico.contieneTicket(ticket)) {
                        problemas.agregar(codigo + ": no aparece en las listas de " + tecnico.getIdUsuario());
                    }
                }
                if (colaGlobal.contiene(ticket)) {
                    problemas.agregar(codigo + ": tiene técnico pero sigue en la cola global");
                }
            } else if (estado == EstadoTicket.RESUELTO) {
                if (tecnico == null || !tecnico.listarResueltos().contiene(ticket)) {
                    problemas.agregar(codigo + ": está resuelto pero no figura en los resueltos de su técnico");
                }
            }
        }
        if (colaGlobal.getTamanio() != abiertos) {
            problemas.agregar("La cola global tiene " + colaGlobal.getTamanio() + " tickets y hay " + abiertos + " abiertos");
        }
        if (indiceVencimientos.getTamanio() != activos) {
            problemas.agregar("El índice de vencimientos tiene " + indiceVencimientos.getTamanio() + " tickets y hay " + activos + " en trámite");
        }
        if (ultimaSecuencia < mayorSecuencia) {
            problemas.agregar("El contador de secuencia (" + ultimaSecuencia + ") es menor que el mayor ticket (" + mayorSecuencia + ")");
        }

        for (Asignatario tecnico : listarTecnicos()) {
            int enAtencion = 0;
            for (Ticket ticket : tecnico.listarActivos()) {
                if (ticket.getAsignatario() != tecnico || !ticket.getEstado().esActivo() || ticketsPorCodigo.obtener(ticket.getCodigoTicket()) != ticket) {
                    problemas.agregar(tecnico.getIdUsuario() + " tiene en sus listas a " + ticket.getCodigoTicket()
                            + ", que ya no le corresponde");
                }
                if (ticket.getEstado() == EstadoTicket.EN_PROGRESO) {
                    enAtencion++;
                }
            }
            if (enAtencion > 1) {
                problemas.agregar(tecnico.getIdUsuario() + " tiene " + enAtencion + " tickets en progreso a la vez");
            }
        }
        return problemas;
    }

    private static <T> ListaEnlazada<T> copiar(ListaEnlazada<T> original) {
        ListaEnlazada<T> copia = new ListaEnlazada<>();
        for (T elemento : original) {
            copia.agregar(elemento);
        }
        return copia;
    }

}
