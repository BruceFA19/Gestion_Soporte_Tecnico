package Presentacion;

import Estructuras.ListaEnlazada;
import modelo.Enums.Especialidad;
import modelo.Enums.EstadoTicket;
import modelo.Enums.RolUsuario;
import modelo.Reportes.ReporteSoporte;
import modelo.Tickets.Incidencia.TicketIncidencia;
import modelo.Tickets.Requerimiento.TicketRequerimiento;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import modelo.Users.Usuario;
import Servicios.AlmacenDatos;
import Servicios.EventoEscalamiento;
import Servicios.GestorSoporteBancario;

import java.nio.file.Path;

public class ControladorPresentacion {

    private final GestorSoporteBancario gestor;
    private Usuario sesion;

    public ControladorPresentacion(GestorSoporteBancario gestor) {
        if (gestor == null) {
            throw new IllegalArgumentException("El controlador necesita el gestor del sistema");
        }
        this.gestor = gestor;
    }

    public GestorSoporteBancario getGestor() {
        return gestor;
    }

    public AlmacenDatos getAlmacen() {
        return gestor.getAlmacen();
    }

    public boolean haySesion() {
        return sesion != null;
    }

    public Usuario getUsuarioActual() {
        return sesion;
    }

    public RolUsuario getRolActual() {
        return (sesion == null) ? null : sesion.getRol();
    }

    public ResultadoOperacion<Usuario> iniciarSesion(String usuarioRed, String contrasena) {
        if (usuarioRed == null || usuarioRed.isBlank()) {
            return ResultadoOperacion.error("Escriba su usuario de red");
        }
        if (contrasena == null || contrasena.isEmpty()) {
            return ResultadoOperacion.error("Escriba su contraseña");
        }
        var resultado = gestor.getUsuarios().iniciarSesion(usuarioRed, contrasena);
        if (!resultado.esCorrecto()) {
            return ResultadoOperacion.error(resultado.getMensaje());
        }
        cerrarSesion();
        sesion = resultado.getUsuario();
        return ResultadoOperacion.exito("Bienvenido/a, " + sesion.getNombreCompleto() + " (" + sesion.getRol().getEtiqueta() + ")", sesion);
    }

    public ResultadoOperacion<Void> cerrarSesion() {
        if (sesion != null) {
            gestor.getDeshacer().limpiar(sesion.getIdUsuario());
            sesion = null;
        }
        return ResultadoOperacion.exito("Sesión cerrada");
    }

    public ListaOpciones pantallasDisponibles() {
        return (sesion == null) ? new ListaOpciones() : Pantalla.opcionesParaRol(sesion.getRol());
    }

    public ResultadoOperacion<Pantalla> abrirPantalla(Pantalla pantalla) {
        if (pantalla == null) {
            return ResultadoOperacion.error("Pantalla desconocida");
        }
        if (pantalla.esPublica()) {
            return ResultadoOperacion.exito(pantalla.getEtiqueta(), pantalla);
        }
        if (sesion == null) {
            return ResultadoOperacion.error("Inicie sesión para continuar");
        }
        if (!pantalla.permiteA(sesion.getRol())) {
            return ResultadoOperacion.error("Su rol (" + sesion.getRol().getEtiqueta() + ") no puede abrir \"" + pantalla.getEtiqueta() + "\"");
        }
        return ResultadoOperacion.exito(pantalla.getEtiqueta(), pantalla);
    }

    public ResultadoOperacion<Usuario> registrarSolicitante(String nombre, String apellido, String cedula, String usuarioRed,
                                                            String contrasena, String confirmacion, String idDepartamento) {
        return ResultadoOperacion.ejecutar("Cuenta creada. Ya puede iniciar sesión", () -> {
            exigirValido(Validadores.validarNombre(nombre, "El nombre"));
            exigirValido(Validadores.validarNombre(apellido, "El apellido"));
            exigirValido(Validadores.validarCedula(cedula));
            exigirValido(Validadores.validarUsuarioRed(usuarioRed));
            exigirValido(Validadores.validarContrasena(contrasena));
            exigirValido(Validadores.validarConfirmacion(contrasena, confirmacion));
            exigirValido(Validadores.validarSeleccion(idDepartamento, "su departamento"));
            return gestor.getUsuarios().registrarSolicitante(nombre.trim(), apellido.trim(), cedula.trim(), usuarioRed.trim(), contrasena, idDepartamento);
        });
    }

    public ResultadoOperacion<Void> cambiarMiContrasena(String actual, String nueva, String confirmacion) {
        return ResultadoOperacion.ejecutar("Contraseña cambiada", () -> {
            Usuario usuario = exigirSesion();
            if (actual == null || actual.isEmpty()) {
                throw new IllegalArgumentException("Escriba su contraseña actual");
            }
            exigirValido(Validadores.validarContrasena(nueva));
            exigirValido(Validadores.validarConfirmacion(nueva, confirmacion));
            if (!gestor.getUsuarios().cambiarContrasena(usuario.getIdUsuario(), actual, nueva)) {
                throw new IllegalArgumentException("La contraseña actual no es correcta");
            }
            return null;
        });
    }

    public PrevisualizacionTicket previsualizarIncidencia(String idTipoProblema, String idEquipo, String bloqueoTexto) {
        return PrevisualizacionTicket.deIncidencia(gestor, (sesion == null) ? "" : sesion.getIdUsuario(), idTipoProblema, idEquipo, bloqueoTexto);
    }

    public PrevisualizacionTicket previsualizarRequerimiento(String idTipoServicio) {
        return PrevisualizacionTicket.deRequerimiento(gestor, (sesion == null) ? "" : sesion.getIdUsuario(), idTipoServicio);
    }

    public ResultadoOperacion<VistaDetalleTicket> crearIncidencia(String idTipoProblema, String idEquipo, String bloqueoTexto,
                                                                  String titulo, String descripcion) {
        return ResultadoOperacion.ejecutar(null, () -> {
            Usuario usuario = exigirRol(RolUsuario.SOLICITANTE);
            exigirValido(Validadores.validarSeleccion(idTipoProblema, "el tipo de problema"));
            exigirValido(Validadores.validarSeleccion(idEquipo, "el equipo afectado"));
            exigirValido(Validadores.validarBloqueo(bloqueoTexto));
            exigirValido(Validadores.validarTitulo(titulo));
            exigirValido(Validadores.validarDescripcion(descripcion));
            TicketIncidencia ticket = gestor.getTickets().crearIncidencia(usuario.getIdUsuario(), idTipoProblema, idEquipo,
                    Validadores.leerEntero(bloqueoTexto), titulo, descripcion);
            return vista(ticket);
        }).conMensaje(m -> mensajeDeCreacion(m.getDato()));
    }

    public ResultadoOperacion<VistaDetalleTicket> crearRequerimiento(String idTipoServicio, String titulo, String descripcion) {
        return ResultadoOperacion.ejecutar(null, () -> {
            Usuario usuario = exigirRol(RolUsuario.SOLICITANTE);
            exigirValido(Validadores.validarSeleccion(idTipoServicio, "el servicio"));
            exigirValido(Validadores.validarTitulo(titulo));
            exigirValido(Validadores.validarDescripcion(descripcion));
            TicketRequerimiento ticket = gestor.getTickets().crearRequerimiento(usuario.getIdUsuario(), idTipoServicio, titulo, descripcion);
            return vista(ticket);
        }).conMensaje(m -> mensajeDeCreacion(m.getDato()));
    }

    private static String mensajeDeCreacion(VistaDetalleTicket vista) {
        return "Ticket " + vista.getCodigo() + " creado. Prioridad " + vista.getPrioridad() + ". Técnico: " + vista.getTecnico();
    }

    public ResultadoOperacion<VistaDetalleTicket> verTicket(String codigo) {
        return ResultadoOperacion.ejecutar("Ticket cargado", () -> vista(exigirTicketVisible(codigo)));
    }

    public ResultadoOperacion<VistaDetalleTicket> atenderSiguiente() {
        return ResultadoOperacion.ejecutar("Atención iniciada", () -> {
            Usuario tecnico = exigirRol(RolUsuario.ASIGNATARIO);
            Ticket ticket = gestor.getTickets().atenderSiguiente(tecnico.getIdUsuario());
            return (ticket == null) ? null : vista(ticket);
        }).conMensaje(m -> m.tieneDato() ? "Atendiendo " + m.getDato().getCodigo() + ": " + m.getDato().getTitulo() : "No tiene tickets pendientes por atender");
    }

    public ResultadoOperacion<VistaDetalleTicket> ponerEnEspera(String codigo, String motivo) {
        return ResultadoOperacion.ejecutar("Ticket en espera del usuario", () -> {
            Usuario tecnico = exigirRol(RolUsuario.ASIGNATARIO);
            exigirValido(Validadores.validarMotivo(motivo));
            gestor.getTickets().ponerEnEspera(tecnico.getIdUsuario(), codigo, motivo);
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> reanudar(String codigo) {
        return ResultadoOperacion.ejecutar("Atención reanudada", () -> {
            Usuario tecnico = exigirRol(RolUsuario.ASIGNATARIO);
            gestor.getTickets().reanudar(tecnico.getIdUsuario(), codigo);
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> resolver(String codigo, String solucion) {
        return ResultadoOperacion.ejecutar("Ticket resuelto. Queda pendiente de la confirmación del solicitante", () -> {
            Usuario tecnico = exigirRol(RolUsuario.ASIGNATARIO);
            exigirValido(Validadores.validarSolucion(solucion));
            gestor.getTickets().resolver(tecnico.getIdUsuario(), codigo, solucion);
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> cerrar(String codigo) {
        return ResultadoOperacion.ejecutar("Ticket cerrado", () -> {
            Usuario usuario = exigirSesion();
            gestor.getTickets().cerrar(codigo, usuario.getIdUsuario());
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> reabrir(String codigo, String motivo) {
        return ResultadoOperacion.ejecutar("Ticket reabierto: el técnico vuelve a atenderlo", () -> {
            Usuario usuario = exigirSesion();
            exigirValido(Validadores.validarMotivo(motivo));
            gestor.getTickets().reabrir(codigo, usuario.getIdUsuario(), motivo);
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> cancelar(String codigo, String motivo) {
        return ResultadoOperacion.ejecutar("Ticket cancelado", () -> {
            Usuario usuario = exigirSesion();
            exigirValido(Validadores.validarMotivo(motivo));
            gestor.getTickets().cancelar(codigo, usuario.getIdUsuario(), motivo);
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> comentar(String codigo, String texto) {
        return ResultadoOperacion.ejecutar("Comentario agregado", () -> {
            Usuario usuario = exigirSesion();
            exigirValido(Validadores.validarComentario(texto));
            gestor.getTickets().agregarComentario(codigo, usuario.getIdUsuario(), texto);
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> aprobar(String codigo) {
        return ResultadoOperacion.ejecutar("Requerimiento aprobado", () -> {
            Usuario usuario = exigirSesion();
            gestor.getTickets().aprobarRequerimiento(codigo, usuario.getIdUsuario());
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> rechazar(String codigo, String motivo) {
        return ResultadoOperacion.ejecutar("Requerimiento rechazado", () -> {
            Usuario usuario = exigirSesion();
            exigirValido(Validadores.validarMotivo(motivo));
            gestor.getTickets().rechazarRequerimiento(codigo, usuario.getIdUsuario(), motivo);
            return vista(codigo);
        });
    }

    public ResultadoOperacion<VistaDetalleTicket> reasignar(String codigo, String idTecnicoDestino) {
        return ResultadoOperacion.ejecutar("Ticket reasignado", () -> {
            Usuario admin = exigirRol(RolUsuario.ADMINISTRADOR);
            exigirValido(Validadores.validarSeleccion(idTecnicoDestino, "el técnico destino"));
            gestor.getTickets().reasignar(codigo, idTecnicoDestino, admin.getIdUsuario());
            return vista(codigo);
        });
    }

    public boolean puedeDeshacer() {
        return sesion != null && gestor.getDeshacer().puedeDeshacer(sesion.getIdUsuario());
    }

    public String describirUltimaAccion() {
        String texto = (sesion == null) ? null : gestor.getDeshacer().describirUltima(sesion.getIdUsuario());
        return (texto == null) ? "" : texto;
    }

    public ResultadoOperacion<VistaDetalleTicket> deshacerUltimaAccion() {
        return ResultadoOperacion.ejecutar(null, () -> {
            Usuario usuario = exigirSesion();
            Ticket ticket = gestor.getDeshacer().deshacerUltima(usuario.getIdUsuario());
            return vista(ticket);
        }).conMensaje(m -> "Acción deshecha. El ticket " + m.getDato().getCodigo() + " está \"" + m.getDato().getEstado() + "\"");
    }

    public ResultadoOperacion<TablaDatos> tablaMisTickets() {
        return ResultadoOperacion.ejecutar(null, () -> {
            Usuario usuario = exigirRol(RolUsuario.SOLICITANTE);
            return FabricaTablas.tickets(gestor.getTickets().listarDeSolicitante(usuario.getIdUsuario()), getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "ticket", "tickets"));
    }

    public ResultadoOperacion<TablaDatos> tablaMiTrabajo() {
        return ResultadoOperacion.ejecutar(null, () -> {
            Usuario tecnico = exigirRol(RolUsuario.ASIGNATARIO);
            return FabricaTablas.tickets(gestor.getTickets().listarActivosDeTecnico(tecnico.getIdUsuario()), getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "ticket en trámite", "tickets en trámite"));
    }

    public ResultadoOperacion<TablaDatos> tablaMisResueltos() {
        return ResultadoOperacion.ejecutar(null, () -> {
            Usuario tecnico = exigirRol(RolUsuario.ASIGNATARIO);
            return FabricaTablas.tickets(gestor.getTickets().listarResueltosDeTecnico(tecnico.getIdUsuario()), getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "ticket resuelto", "tickets resueltos"));
    }

    public ResultadoOperacion<TablaDatos> tablaTodosLosTickets(String idEstado, String texto) {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            EstadoTicket estado = leerEstado(idEstado);
            boolean hayTexto = texto != null && !texto.isBlank();
            ListaEnlazada<Ticket> base = hayTexto ? gestor.getTickets().buscarPorTexto(texto)
                    : (estado == null ? gestor.getTickets().listarTodos() : gestor.getTickets().listarPorEstado(estado));
            ListaEnlazada<Ticket> filtrados = new ListaEnlazada<>();
            for (Ticket ticket : base) {
                if (estado == null || ticket.getEstado() == estado) {
                    filtrados.agregar(ticket);
                }
            }
            return FabricaTablas.tickets(filtrados, getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "ticket", "tickets"));
    }

    public ResultadoOperacion<TablaDatos> tablaPorAprobar() {
        return ResultadoOperacion.ejecutar(null, () -> {
            Usuario usuario = exigirSesion();
            if (usuario.getRol() == RolUsuario.ADMINISTRADOR) {
                return FabricaTablas.tickets(gestor.getTickets().listarPendientesDeAprobacion(), getAlmacen());
            }
            exigirRol(RolUsuario.ASIGNATARIO);
            return FabricaTablas.tickets(((Asignatario) usuario).listarPendientesAprobacion(), getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "requerimiento por aprobar", "requerimientos por aprobar"));
    }

    public ResultadoOperacion<TablaDatos> tablaColaGlobal() {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            return FabricaTablas.tickets(gestor.getTickets().listarColaGlobal(), getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "ticket esperando técnico", "tickets esperando técnico"));
    }

    public ResultadoOperacion<TablaDatos> tablaVencidos() {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            return FabricaTablas.tickets(gestor.getSla().listarVencidos(), getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "ticket vencido", "tickets vencidos"));
    }

    public ResultadoOperacion<TablaDatos> tablaRutaDeVisitas() {
        return ResultadoOperacion.ejecutar(null, () -> {
            Asignatario tecnico = (Asignatario) exigirRol(RolUsuario.ASIGNATARIO);
            return FabricaTablas.ruta(gestor.getAsignacion().planificarRutaDeVisitas(tecnico), getAlmacen());
        }).conMensaje(m -> "Ruta de visitas: " + m.getDato().getCantidadFilas() + " paradas en la tabla");
    }

    public ResultadoOperacion<TablaDatos> tablaPorVencer(String horasTexto) {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            exigirValido(Validadores.validarEntero(horasTexto, "Las horas", 1, 720));
            return FabricaTablas.tickets(gestor.getSla().listarPorVencer(Validadores.leerEntero(horasTexto)), getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "ticket por vencer", "tickets por vencer"));
    }

    public ResultadoOperacion<TablaDatos> revisarPlazos() {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            ListaEnlazada<EventoEscalamiento> eventos = gestor.getSla().revisarYEscalar();
            return FabricaTablas.escalamientos(eventos);
        }).conMensaje(m -> m.getDato().estaVacia() ? "Todos los tickets están dentro de su plazo" : contar(m.getDato(), "ticket escalado", "tickets escalados"));
    }

    public ResultadoOperacion<TablaDatos> tablaUsuarios() {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            return FabricaTablas.usuarios(gestor.getUsuarios().listarTodos());
        }).conMensaje(m -> contar(m.getDato(), "usuario", "usuarios"));
    }

    public ResultadoOperacion<TablaDatos> tablaTecnicos() {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            return FabricaTablas.tecnicos(gestor.getUsuarios().listarTecnicos(), getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "técnico", "técnicos"));
    }

    public ResultadoOperacion<TablaDatos> tablaAuditoria() {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            return FabricaTablas.auditoria(getAlmacen().listarAuditoria());
        }).conMensaje(m -> contar(m.getDato(), "registro", "registros"));
    }

    public ResultadoOperacion<TablaDatos> tablaRendimientoTecnicos() {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            return FabricaTablas.rendimiento(gestor.getReportes().calcularRendimientoTecnicos());
        }).conMensaje(m -> contar(m.getDato(), "técnico", "técnicos"));
    }

    public ResultadoOperacion<TablaDatos> tablaDepartamentos() {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            return FabricaTablas.departamentos(getAlmacen());
        }).conMensaje(m -> contar(m.getDato(), "departamento", "departamentos"));
    }

    public ResultadoOperacion<TablaDatos> tablaCandidatos(String codigo) {
        return ResultadoOperacion.ejecutar(null, () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            Ticket ticket = exigirTicket(codigo);
            return FabricaTablas.candidatos(gestor.getAsignacion().evaluarCandidatos(ticket));
        }).conMensaje(m -> m.getDato().estaVacia() ? "Ningún técnico disponible para este ticket" : contar(m.getDato(), "técnico disponible", "técnicos disponibles"));
    }

    public ResultadoOperacion<TablaDatos> tablaComentarios(String codigo) {
        return ResultadoOperacion.ejecutar(null, () -> FabricaTablas.comentarios(exigirTicketVisible(codigo)))
                .conMensaje(m -> contar(m.getDato(), "comentario", "comentarios"));
    }

    public ResultadoOperacion<TablaDatos> tablaDeshacer() {
        return ResultadoOperacion.ejecutar(null, () -> {
            Usuario usuario = exigirSesion();
            return FabricaTablas.deshacer(gestor.getDeshacer().listar(usuario.getIdUsuario()));
        }).conMensaje(m -> contar(m.getDato(), "acción que se puede deshacer", "acciones que se pueden deshacer"));
    }

    public ResultadoOperacion<TablaDatos> reporteComoTabla(String idUnidad) {
        return ResultadoOperacion.ejecutar("Reporte generado", () -> FabricaTablas.reporte(generarReporte(idUnidad)));
    }

    public ResultadoOperacion<String> reporteComoTexto(String idUnidad) {
        return ResultadoOperacion.ejecutar("Reporte generado", () -> generarReporte(idUnidad).getResumenTexto());
    }

    public ResultadoOperacion<Void> exportarReporte(Path destino, String idUnidad) {
        return ResultadoOperacion.ejecutar("Reporte exportado", () -> {
            exigirRol(RolUsuario.ADMINISTRADOR);
            gestor.getReportes().exportarATexto(generarReporte(idUnidad), destino);
            return null;
        });
    }

    private ReporteSoporte generarReporte(String idUnidad) {
        Usuario usuario = exigirSesion();
        if (usuario.getRol() == RolUsuario.ASIGNATARIO) {
            return gestor.getReportes().generarDeTecnico(usuario.getIdUsuario());
        }
        exigirRol(RolUsuario.ADMINISTRADOR);
        return (idUnidad == null || idUnidad.isBlank()) ? gestor.getReportes().generarGeneral() : gestor.getReportes().generarDeUnidad(idUnidad);
    }

    public ResultadoOperacion<Asignatario> registrarTecnico(String nombre, String apellido, String cedula, String usuarioRed,
                                                            String contrasena, String idEspecialidad, String idAgenciaBase) {
        return ResultadoOperacion.ejecutar("Técnico registrado", () -> {
            Usuario admin = exigirRol(RolUsuario.ADMINISTRADOR);
            exigirValido(Validadores.validarNombre(nombre, "El nombre"));
            exigirValido(Validadores.validarNombre(apellido, "El apellido"));
            exigirValido(Validadores.validarCedula(cedula));
            exigirValido(Validadores.validarUsuarioRed(usuarioRed));
            exigirValido(Validadores.validarContrasena(contrasena));
            exigirValido(Validadores.validarSeleccion(idEspecialidad, "la especialidad"));
            exigirValido(Validadores.validarSeleccion(idAgenciaBase, "la agencia base"));
            Especialidad especialidad = leerEspecialidad(idEspecialidad);
            return gestor.getUsuarios().registrarTecnico(admin.getIdUsuario(), nombre.trim(), apellido.trim(), cedula.trim(),
                    usuarioRed.trim(), contrasena, especialidad, idAgenciaBase);
        });
    }

    public ResultadoOperacion<Void> activarTecnico(String idTecnico) {
        return ResultadoOperacion.ejecutar("Técnico activado: recibe lo que esperaba en la cola global", () -> {
            gestor.getUsuarios().activarTecnico(exigirRol(RolUsuario.ADMINISTRADOR).getIdUsuario(), idTecnico);
            return null;
        });
    }

    public ResultadoOperacion<Integer> desactivarTecnico(String idTecnico) {
        return ResultadoOperacion.ejecutar(null, () ->
                gestor.getUsuarios().desactivarTecnico(exigirRol(RolUsuario.ADMINISTRADOR).getIdUsuario(), idTecnico)
        ).conMensaje(m -> "Técnico desactivado. Tickets redistribuidos: " + m.getDato());
    }

    public ResultadoOperacion<Void> desbloquearUsuario(String idUsuario) {
        return ResultadoOperacion.ejecutar("Cuenta desbloqueada", () -> {
            gestor.getUsuarios().desbloquear(exigirRol(RolUsuario.ADMINISTRADOR).getIdUsuario(), idUsuario);
            return null;
        });
    }

    public ResultadoOperacion<Void> restablecerContrasena(String idUsuario, String nueva) {
        return ResultadoOperacion.ejecutar("Contraseña restablecida", () -> {
            Usuario admin = exigirRol(RolUsuario.ADMINISTRADOR);
            exigirValido(Validadores.validarContrasena(nueva));
            gestor.getUsuarios().restablecerContrasena(admin.getIdUsuario(), idUsuario, nueva);
            return null;
        });
    }

    public ResultadoOperacion<Void> eliminarUsuario(String idUsuario) {
        return ResultadoOperacion.ejecutar("Usuario eliminado", () -> {
            gestor.getUsuarios().eliminarUsuario(exigirRol(RolUsuario.ADMINISTRADOR).getIdUsuario(), idUsuario);
            return null;
        });
    }

    public ResultadoOperacion<String> crearDepartamento(String idAgencia, String nombre, String criticidadTexto) {
        return ResultadoOperacion.ejecutar("Departamento creado", () -> {
            Usuario admin = exigirRol(RolUsuario.ADMINISTRADOR);
            exigirValido(Validadores.validarSeleccion(idAgencia, "la agencia"));
            exigirValido(Validadores.validarNombreDepartamento(nombre));
            exigirValido(Validadores.validarCriticidad(criticidadTexto));
            return gestor.getOrganizacion().crearDepartamento(admin.getIdUsuario(), idAgencia, nombre, Validadores.leerEntero(criticidadTexto)).getId();
        });
    }

    public ResultadoOperacion<Void> cambiarCriticidad(String idDepartamento, String criticidadTexto) {
        return ResultadoOperacion.ejecutar("Criticidad actualizada: los tickets nuevos usarán el valor nuevo", () -> {
            Usuario admin = exigirRol(RolUsuario.ADMINISTRADOR);
            exigirValido(Validadores.validarSeleccion(idDepartamento, "el departamento"));
            exigirValido(Validadores.validarCriticidad(criticidadTexto));
            gestor.getOrganizacion().cambiarCriticidad(admin.getIdUsuario(), idDepartamento, Validadores.leerEntero(criticidadTexto));
            return null;
        });
    }

    public boolean hayCambiosSinGuardar() {
        return gestor.hayCambiosSinGuardar();
    }

    public ResultadoOperacion<Void> guardar() {
        return ResultadoOperacion.ejecutar("Datos guardados", () -> {
            gestor.guardar();
            return null;
        });
    }

    private Usuario exigirSesion() {
        if (sesion == null) {
            throw new SecurityException("Inicie sesión para continuar");
        }
        return sesion;
    }

    private Usuario exigirRol(RolUsuario rol) {
        Usuario usuario = exigirSesion();
        if (usuario.getRol() != rol) {
            throw new SecurityException("Esta acción es solo para el rol " + rol.getEtiqueta());
        }
        return usuario;
    }

    private static void exigirValido(String error) {
        if (Validadores.hayError(error)) {
            throw new IllegalArgumentException(error);
        }
    }

    private Ticket exigirTicket(String codigo) {
        exigirValido(Validadores.validarCodigoTicket(codigo));
        Ticket ticket = gestor.getTickets().buscarPorCodigo(codigo);
        if (ticket == null) {
            throw new IllegalArgumentException("No existe el ticket " + codigo.trim().toUpperCase());
        }
        return ticket;
    }

    private Ticket exigirTicketVisible(String codigo) {
        Usuario usuario = exigirSesion();
        Ticket ticket = exigirTicket(codigo);
        boolean visible = usuario.getRol() == RolUsuario.ADMINISTRADOR
                || ticket.getSolicitante().equals(usuario)
                || (ticket.getAsignatario() != null && ticket.getAsignatario().equals(usuario));
        if (!visible) {
            throw new SecurityException("No tiene permiso para ver el ticket " + ticket.getCodigoTicket());
        }
        return ticket;
    }

    private VistaDetalleTicket vista(String codigo) {
        return vista(exigirTicket(codigo));
    }

    private VistaDetalleTicket vista(Ticket ticket) {
        return new VistaDetalleTicket(ticket, exigirSesion(), getAlmacen());
    }

    private static EstadoTicket leerEstado(String idEstado) {
        if (idEstado == null || idEstado.isBlank()) {
            return null;
        }
        for (EstadoTicket estado : EstadoTicket.values()) {
            if (estado.name().equals(idEstado)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("Estado desconocido: " + idEstado);
    }

    private static Especialidad leerEspecialidad(String id) {
        for (Especialidad especialidad : Especialidad.values()) {
            if (especialidad.name().equals(id)) {
                return especialidad;
            }
        }
        throw new IllegalArgumentException("Especialidad desconocida: " + id);
    }

    private static String contar(TablaDatos tabla, String singular, String plural) {
        int filas = tabla.getCantidadFilas();
        return filas + " " + (filas == 1 ? singular : plural);
    }
}
