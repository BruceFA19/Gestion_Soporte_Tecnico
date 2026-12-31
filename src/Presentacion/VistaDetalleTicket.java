package Presentacion;

import modelo.Auditoria.AccionAuditoria;
import modelo.Enums.EstadoTicket;
import modelo.Enums.RolUsuario;
import modelo.Organizacion.UnidadOrganizativa;
import modelo.Tickets.Comentario;
import modelo.Tickets.Requerimiento.TicketRequerimiento;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import modelo.Users.Solicitante;
import modelo.Users.Usuario;
import Servicios.AlmacenDatos;

public final class VistaDetalleTicket {

    private final String codigo;
    private final String tipo;
    private final String nombreTipo;
    private final String titulo;
    private final String descripcion;
    private final String estado;
    private final String prioridad;
    private final String justificacionPrioridad;
    private final String solicitante;
    private final String departamento;
    private final String tecnico;
    private final String fechaCreacion;
    private final String fechaLimite;
    private final String plazo;
    private final String fechaAsignacion;
    private final String fechaInicioAtencion;
    private final String fechaResolucion;
    private final String fechaCierre;
    private final String nivelEscalamiento;
    private final String aprobacion;
    private final String motivoRechazo;
    private final String solucion;
    private final String comentarios;
    private final String historial;
    private final int cantidadComentarios;

    private final boolean puedeAtender;
    private final boolean puedePonerEnEspera;
    private final boolean puedeReanudar;
    private final boolean puedeResolver;
    private final boolean puedeCerrar;
    private final boolean puedeReabrir;
    private final boolean puedeCancelar;
    private final boolean puedeComentar;
    private final boolean puedeAprobar;
    private final boolean puedeRechazar;
    private final boolean puedeReasignar;

    public VistaDetalleTicket(Ticket ticket, Usuario actor, AlmacenDatos almacen) {
        if (ticket == null || actor == null || almacen == null) {
            throw new IllegalArgumentException("La vista necesita el ticket, el usuario y el almacén");
        }
        EstadoTicket estadoTicket = ticket.getEstado();
        Asignatario asignado = ticket.getAsignatario();
        boolean esAdmin = actor.getRol() == RolUsuario.ADMINISTRADOR;
        boolean esDuenio = ticket.getSolicitante().equals(actor);
        boolean esTecnicoDelTicket = asignado != null && asignado.equals(actor);
        boolean duenioOAdmin = esDuenio || esAdmin;
        boolean tecnicoLibre = esTecnicoDelTicket && asignado.getTicketEnAtencion() == null;

        this.codigo = ticket.getCodigoTicket();
        this.tipo = ticket.getTipoTicket();
        this.nombreTipo = ticket.getNombreTipo();
        this.titulo = ticket.getTitulo();
        this.descripcion = ticket.getDescripcion();
        this.estado = estadoTicket.getEtiqueta();
        this.prioridad = Formato.prioridad(ticket);
        this.justificacionPrioridad = ticket.getJustificacionPrioridad();
        this.solicitante = ticket.getSolicitante().getNombreCompleto();
        this.departamento = textoDepartamento(ticket.getSolicitante(), almacen);
        this.tecnico = (asignado == null)
                ? (estadoTicket.esActivo() ? "Sin asignar (en la cola global)" : Formato.SIN_DATO)
                : asignado.getNombreCompleto() + " (" + asignado.getEspecialidad().getEtiqueta() + ")";
        this.fechaCreacion = Formato.fecha(ticket.getFechaCreacion());
        this.fechaLimite = Formato.fecha(ticket.getFechaLimiteResolucion());
        this.plazo = Formato.plazo(ticket, almacen.ahora());
        this.fechaAsignacion = Formato.fecha(ticket.getFechaAsignacion());
        this.fechaInicioAtencion = Formato.fecha(ticket.getFechaInicioAtencion());
        this.fechaResolucion = Formato.fecha(ticket.getFechaResolucion());
        this.fechaCierre = Formato.fecha(ticket.getFechaCierre());
        int nivel = ticket.getNivelEscalamiento();
        this.nivelEscalamiento = (nivel == 0)
                ? "Sin escalar: " + almacen.getRedEscalamiento().getNombreNivel(0)
                : almacen.getRedEscalamiento().getNombreNivel(nivel) + " (escalado " + nivel + (nivel == 1 ? " vez)" : " veces)");
        if (ticket instanceof TicketRequerimiento) {
            TicketRequerimiento requerimiento = (TicketRequerimiento) ticket;
            this.aprobacion = requerimiento.getEstadoAprobacion();
            this.motivoRechazo = (requerimiento.getMotivoRechazo() == null) ? Formato.SIN_DATO : requerimiento.getMotivoRechazo();
        } else {
            this.aprobacion = "No aplica";
            this.motivoRechazo = Formato.SIN_DATO;
        }
        this.solucion = (ticket.getSolucion() == null) ? Formato.SIN_DATO : ticket.getSolucion();
        this.cantidadComentarios = ticket.getCantidadComentarios();
        this.comentarios = textoComentarios(ticket);
        this.historial = textoHistorial(almacen, codigo);

        boolean pendienteDeAprobar = ticket.requiereAprobacionPendiente();
        this.puedeAtender = esTecnicoDelTicket && estadoTicket == EstadoTicket.ASIGNADO && !pendienteDeAprobar
                && tecnicoLibre && asignado.obtenerSiguiente() != null && asignado.obtenerSiguiente().equals(ticket);
        this.puedePonerEnEspera = esTecnicoDelTicket && estadoTicket == EstadoTicket.EN_PROGRESO;
        this.puedeReanudar = esTecnicoDelTicket && estadoTicket == EstadoTicket.EN_ESPERA_USUARIO && tecnicoLibre;
        this.puedeResolver = esTecnicoDelTicket && estadoTicket == EstadoTicket.EN_PROGRESO;
        this.puedeCerrar = duenioOAdmin && estadoTicket == EstadoTicket.RESUELTO;
        this.puedeReabrir = duenioOAdmin && estadoTicket == EstadoTicket.RESUELTO && asignado != null
                && asignado.getTicketEnAtencion() == null && contieneResuelto(asignado, ticket);
        this.puedeCancelar = duenioOAdmin && estadoTicket.esActivo() && estadoTicket != EstadoTicket.EN_PROGRESO;
        this.puedeComentar = (esDuenio || esTecnicoDelTicket || esAdmin) && !estadoTicket.esFinal();
        boolean puedeDecidir = (esTecnicoDelTicket || esAdmin) && ticket instanceof TicketRequerimiento && pendienteDeAprobar;
        this.puedeAprobar = puedeDecidir;
        this.puedeRechazar = puedeDecidir;
        this.puedeReasignar = esAdmin && estadoTicket == EstadoTicket.ASIGNADO && asignado != null;
    }

    private static boolean contieneResuelto(Asignatario tecnico, Ticket ticket) {
        for (Ticket resuelto : tecnico.listarResueltos()) {
            if (resuelto.equals(ticket)) {
                return true;
            }
        }
        return false;
    }

    private static String textoDepartamento(Solicitante solicitante, AlmacenDatos almacen) {
        UnidadOrganizativa departamento = solicitante.getDepartamento();
        if (departamento == null) {
            return Formato.SIN_DATO;
        }
        return almacen.getOrganigrama().existe(departamento.getId())
                ? almacen.getOrganigrama().obtenerRuta(departamento.getId()) : departamento.getNombre();
    }

    private static String textoComentarios(Ticket ticket) {
        if (ticket.getCantidadComentarios() == 0) {
            return "Sin comentarios";
        }
        StringBuilder texto = new StringBuilder();
        for (Comentario comentario : ticket.getComentarios()) {
            if (texto.length() > 0) {
                texto.append('\n');
            }
            texto.append('[').append(Formato.fecha(comentario.getFechaCreacion())).append("] ")
                    .append(comentario.getNombreAutor()).append(": ").append(comentario.getTexto());
        }
        return texto.toString();
    }

    private static String textoHistorial(AlmacenDatos almacen, String codigoTicket) {
        StringBuilder texto = new StringBuilder();
        for (AccionAuditoria accion : almacen.listarAuditoriaDeTicket(codigoTicket)) {
            if (texto.length() > 0) {
                texto.append('\n');
            }
            texto.append('[').append(Formato.fecha(accion.getFecha())).append("] ").append(accion.getTipo().getEtiqueta());
            if (accion.getDetalle() != null && !accion.getDetalle().isEmpty()) {
                texto.append(" — ").append(accion.getDetalle());
            }
        }
        return texto.length() == 0 ? "Sin movimientos" : texto.toString();
    }

    public String getCodigo() { return codigo; }
    public String getTipo() { return tipo; }
    public String getNombreTipo() { return nombreTipo; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public String getEstado() { return estado; }
    public String getPrioridad() { return prioridad; }
    public String getJustificacionPrioridad() { return justificacionPrioridad; }
    public String getSolicitante() { return solicitante; }
    public String getDepartamento() { return departamento; }
    public String getTecnico() { return tecnico; }
    public String getFechaCreacion() { return fechaCreacion; }
    public String getFechaLimite() { return fechaLimite; }
    public String getPlazo() { return plazo; }
    public String getFechaAsignacion() { return fechaAsignacion; }
    public String getFechaInicioAtencion() { return fechaInicioAtencion; }
    public String getFechaResolucion() { return fechaResolucion; }
    public String getFechaCierre() { return fechaCierre; }
    public String getNivelEscalamiento() { return nivelEscalamiento; }
    public String getAprobacion() { return aprobacion; }
    public String getMotivoRechazo() { return motivoRechazo; }
    public String getSolucion() { return solucion; }
    public String getComentarios() { return comentarios; }
    public String getHistorial() { return historial; }
    public int getCantidadComentarios() { return cantidadComentarios; }

    public boolean puedeAtender() { return puedeAtender; }
    public boolean puedePonerEnEspera() { return puedePonerEnEspera; }
    public boolean puedeReanudar() { return puedeReanudar; }
    public boolean puedeResolver() { return puedeResolver; }
    public boolean puedeCerrar() { return puedeCerrar; }
    public boolean puedeReabrir() { return puedeReabrir; }
    public boolean puedeCancelar() { return puedeCancelar; }
    public boolean puedeComentar() { return puedeComentar; }
    public boolean puedeAprobar() { return puedeAprobar; }
    public boolean puedeRechazar() { return puedeRechazar; }
    public boolean puedeReasignar() { return puedeReasignar; }

    public String toTextoCompleto() {
        StringBuilder t = new StringBuilder();
        t.append(codigo).append(" — ").append(titulo).append('\n');
        t.append("Tipo: ").append(tipo).append(" (").append(nombreTipo).append(")\n");
        t.append("Estado: ").append(estado).append(" | Prioridad: ").append(prioridad).append('\n');
        t.append("Solicitante: ").append(solicitante).append(" — ").append(departamento).append('\n');
        t.append("Técnico: ").append(tecnico).append('\n');
        t.append("Creado: ").append(fechaCreacion).append(" | Límite: ").append(fechaLimite).append(" (").append(plazo).append(")\n");
        t.append("Escalamiento: ").append(nivelEscalamiento).append('\n');
        t.append("Aprobación: ").append(aprobacion).append('\n');
        t.append("Descripción: ").append(descripcion).append('\n');
        t.append("Prioridad calculada: ").append(justificacionPrioridad).append('\n');
        t.append("Solución: ").append(solucion).append('\n');
        t.append("Comentarios:\n").append(comentarios);
        return t.toString();
    }

    @Override
    public String toString() {
        return codigo + " [" + estado + "]";
    }
}
