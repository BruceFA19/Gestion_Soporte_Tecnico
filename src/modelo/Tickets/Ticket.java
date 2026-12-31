package modelo.Tickets;

import Estructuras.ListaEnlazada;
import modelo.Claves.ClavePrioridad;
import modelo.Claves.ClaveVencimiento;
import modelo.Enums.Especialidad;
import modelo.Enums.EstadoTicket;
import modelo.Enums.NivelPrioridad;
import modelo.Users.Asignatario;
import modelo.Users.Solicitante;
import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

public abstract class Ticket implements Comparable<Ticket>, Serializable{

	private static final long serialVersionUID = 1L;

    public static final String PREFIJO_CODIGO = "TCK-";
    public static final int MAXIMO_NIVELES_ESCALAMIENTO = 3;
    public static final int PUNTOS_POR_ESCALAMIENTO = 3;

    private final long secuencia;
    private final String codigoTicket;
    private final Solicitante solicitante;
    private final String titulo;
    private final String descripcion;
    private final LocalDateTime fechaCreacion;
    private final LocalDateTime fechaLimiteResolucion;
    private final int puntajeBase;
    private final ListaEnlazada<Comentario> comentarios;

    private Asignatario asignatario;
    private EstadoTicket estado;
    private int nivelEscalamiento;
    private String solucion;
    private LocalDateTime fechaAsignacion;
    private LocalDateTime fechaInicioAtencion;
    private LocalDateTime fechaResolucion;
    private LocalDateTime fechaCierre;

    protected Ticket(long secuencia, Solicitante solicitante, String titulo, String descripcion,
                     LocalDateTime fechaCreacion, int puntajeBase, int horasLimite) {
        if (secuencia < 1) {
            throw new IllegalArgumentException("El número de secuencia debe ser mayor que cero");
        }
        if (solicitante == null) {
            throw new IllegalArgumentException("El ticket necesita un solicitante");
        }
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("El título no puede estar vacío");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripción no puede estar vacía");
        }
        if (fechaCreacion == null) {
            throw new IllegalArgumentException("El ticket necesita una fecha de creación");
        }
        if (puntajeBase < 1) {
            throw new IllegalArgumentException("El puntaje de prioridad debe ser al menos 1");
        }
        if (horasLimite < 1) {
            throw new IllegalArgumentException("El plazo de resolución debe ser de al menos 1 hora");
        }
        this.secuencia = secuencia;
        this.codigoTicket = formatearCodigo(secuencia);
        this.solicitante = solicitante;
        this.titulo = titulo.trim();
        this.descripcion = descripcion.trim();
        this.fechaCreacion = fechaCreacion;
        this.fechaLimiteResolucion = fechaCreacion.plusHours(horasLimite);
        this.puntajeBase = puntajeBase;
        this.comentarios = new ListaEnlazada<>();
        this.estado = EstadoTicket.ABIERTO;
        this.nivelEscalamiento = 0;
    }

    public static String formatearCodigo(long secuencia) {
        return PREFIJO_CODIGO + String.format(Locale.ROOT, "%03d", secuencia);
    }

    public static long extraerSecuencia(String codigo) {
        if (codigo == null) {
            return -1;
        }
        String normalizado = codigo.trim().toUpperCase();
        if (!normalizado.startsWith(PREFIJO_CODIGO) || normalizado.length() == PREFIJO_CODIGO.length()) {
            return -1;
        }
        long valor = 0;
        for (int i = PREFIJO_CODIGO.length(); i < normalizado.length(); i++) {
            char c = normalizado.charAt(i);
            if (c < '0' || c > '9' || valor > (Long.MAX_VALUE - 9) / 10) {
                return -1;
            }
            valor = valor * 10 + (c - '0');
        }
        return (valor >= 1) ? valor : -1;
    }

    public int getPuntajePrioridad() {
        return puntajeBase + nivelEscalamiento * PUNTOS_POR_ESCALAMIENTO;
    }

    public NivelPrioridad getNivelPrioridad() {
        return NivelPrioridad.desdePuntaje(getPuntajePrioridad());
    }

    @Override
    public int compareTo(Ticket otro) {
        return Integer.compare(this.getPuntajePrioridad(), otro.getPuntajePrioridad());
    }

    public ClavePrioridad getClavePrioridad() {
        return new ClavePrioridad(getPuntajePrioridad(), secuencia);
    }

    public ClaveVencimiento getClaveVencimiento() {
        return new ClaveVencimiento(fechaLimiteResolucion, secuencia);
    }

    public boolean escalar() {
        if (!estado.esActivo() || nivelEscalamiento >= MAXIMO_NIVELES_ESCALAMIENTO) {
            return false;
        }
        nivelEscalamiento++;
        return true;
    }

    public int getNivelEscalamiento() {
        return nivelEscalamiento;
    }

    public void asignarA(Asignatario tecnico, LocalDateTime momento) {
        if (tecnico == null) {
            throw new IllegalArgumentException("El técnico no puede ser nulo");
        }
        if (estado != EstadoTicket.ABIERTO) {
            throw new IllegalStateException("Solo se puede asignar un ticket abierto; " + codigoTicket + " está \"" + estado.getEtiqueta() + "\"");
        }
        transicionar(EstadoTicket.ASIGNADO, momento);
        this.asignatario = tecnico;
    }

    public void asignarA(Asignatario tecnico) {
        asignarA(tecnico, LocalDateTime.now());
    }

    public void liberar(LocalDateTime momento) {
        transicionar(EstadoTicket.ABIERTO, momento);
    }

    public void liberar() {
        liberar(LocalDateTime.now());
    }

    public void iniciarAtencion(LocalDateTime momento) {
        transicionar(EstadoTicket.EN_PROGRESO, momento);
    }

    public void iniciarAtencion() {
        iniciarAtencion(LocalDateTime.now());
    }

    public void ponerEnEsperaUsuario(LocalDateTime momento) {
        transicionar(EstadoTicket.EN_ESPERA_USUARIO, momento);
    }

    public void reanudar(LocalDateTime momento) {
        if (estado != EstadoTicket.EN_ESPERA_USUARIO) {
            throw new IllegalStateException("Solo se reanuda un ticket en espera del usuario; " + codigoTicket + " está \"" + estado.getEtiqueta() + "\"");
        }
        transicionar(EstadoTicket.EN_PROGRESO, momento);
    }

    public void resolver(String solucionAplicada, LocalDateTime momento) {
        if (solucionAplicada == null || solucionAplicada.isBlank()) {
            throw new IllegalArgumentException("Debe indicar la solución aplicada");
        }
        transicionar(EstadoTicket.RESUELTO, momento);
        this.solucion = solucionAplicada.trim();
    }

    public void resolver(String solucionAplicada) {
        resolver(solucionAplicada, LocalDateTime.now());
    }

    public void cerrar(LocalDateTime momento) {
        transicionar(EstadoTicket.CERRADO, momento);
    }

    public void reabrir(LocalDateTime momento) {
        if (estado != EstadoTicket.RESUELTO) {
            throw new IllegalStateException("Solo se reabre un ticket resuelto; " + codigoTicket + " está \"" + estado.getEtiqueta() + "\"");
        }
        transicionar(EstadoTicket.EN_PROGRESO, momento);
    }

    public void cancelar(LocalDateTime momento) {
        transicionar(EstadoTicket.CANCELADO, momento);
    }

    public void cancelar() {
        cancelar(LocalDateTime.now());
    }

    private void transicionar(EstadoTicket nuevo, LocalDateTime momento) {
        if (momento == null) {
            throw new IllegalArgumentException("La fecha del cambio no puede ser nula");
        }
        if (!estado.puedeCambiarA(nuevo)) {
            throw new IllegalStateException("El ticket " + codigoTicket + " no puede pasar de \"" + estado.getEtiqueta()
                    + "\" a \"" + nuevo.getEtiqueta() + "\"");
        }
        switch (nuevo) {
            case ASIGNADO:
                if (fechaAsignacion == null) {
                    fechaAsignacion = momento;
                }
                break;
            case EN_PROGRESO:
                if (fechaInicioAtencion == null) {
                    fechaInicioAtencion = momento;
                }
                if (estado == EstadoTicket.RESUELTO) {
                    fechaResolucion = null;
                }
                break;
            case RESUELTO:
                fechaResolucion = momento;
                break;
            case CERRADO:
            case CANCELADO:
                fechaCierre = momento;
                break;
            case ABIERTO:
                asignatario = null;
                fechaInicioAtencion = null;
                break;
            default:
                break;
        }
        estado = nuevo;
    }

    public boolean estaVencido(LocalDateTime ahora) {
        return estado.esActivo() && ahora.isAfter(fechaLimiteResolucion);
    }

    public long getMinutosRestantes(LocalDateTime ahora) {
        return Duration.between(ahora, fechaLimiteResolucion).toMinutes();
    }

    public boolean cumplioPlazo() {
        return fechaResolucion != null && !fechaResolucion.isAfter(fechaLimiteResolucion);
    }

    public boolean fueResuelto() {
        return fechaResolucion != null;
    }

    public long getTiempoEsperaMinutos() {
        return (fechaAsignacion == null) ? -1 : Duration.between(fechaCreacion, fechaAsignacion).toMinutes();
    }

    public long getTiempoAtencionMinutos() {
        return (fechaInicioAtencion == null || fechaResolucion == null) ? -1 : Duration.between(fechaInicioAtencion, fechaResolucion).toMinutes();
    }

    public long getTiempoResolucionMinutos() {
        return (fechaResolucion == null) ? -1 : Duration.between(fechaCreacion, fechaResolucion).toMinutes();
    }

    public void agregarComentario(Comentario comentario) {
        if (comentario == null) {
            throw new IllegalArgumentException("El comentario no puede ser nulo");
        }
        if (estado.esFinal()) {
            throw new IllegalStateException("No se puede comentar el ticket " + codigoTicket + ": está \"" + estado.getEtiqueta() + "\"");
        }
        comentarios.agregar(comentario);
    }

    public Iterable<Comentario> getComentarios() {
        return comentarios;
    }

    public int getCantidadComentarios() {
        return comentarios.getTamanio();
    }

    public long getSecuencia() {
        return secuencia;
    }

    public String getCodigoTicket() {
        return codigoTicket;
    }

    public Solicitante getSolicitante() {
        return solicitante;
    }

    public Asignatario getAsignatario() {
        return asignatario;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public EstadoTicket getEstado() {
        return estado;
    }

    public String getSolucion() {
        return solucion;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaLimiteResolucion() {
        return fechaLimiteResolucion;
    }

    public LocalDateTime getFechaAsignacion() {
        return fechaAsignacion;
    }

    public LocalDateTime getFechaInicioAtencion() {
        return fechaInicioAtencion;
    }

    public LocalDateTime getFechaResolucion() {
        return fechaResolucion;
    }

    public LocalDateTime getFechaCierre() {
        return fechaCierre;
    }

    public abstract String getTipoTicket();

    public abstract String getNombreTipo();

    public abstract Especialidad getEspecialidadRequerida();

    public abstract String getJustificacionPrioridad();

    public boolean requiereAprobacionPendiente() {
        return false;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Ticket)) {
            return false;
        }
        return codigoTicket.equals(((Ticket) otro).codigoTicket);
    }

    @Override
    public int hashCode() {
        return codigoTicket.hashCode();
    }

    @Override
    public String toString() {
        return codigoTicket + " - " + titulo;
    }
	
}
