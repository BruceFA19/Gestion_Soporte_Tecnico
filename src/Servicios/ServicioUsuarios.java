package Servicios;

import Estructuras.ListaEnlazada;
import modelo.Auditoria.AccionAuditoria;
import modelo.Enums.Especialidad;
import modelo.Enums.ResultadoAcceso;
import modelo.Enums.RolUsuario;
import modelo.Enums.TipoAccion;
import modelo.Enums.TipoUnidad;
import modelo.Organizacion.UnidadOrganizativa;
import modelo.Tickets.Ticket;
import modelo.Users.Administrador;
import modelo.Users.Asignatario;
import modelo.Users.Solicitante;
import modelo.Users.Usuario;
import java.util.Locale;

public class ServicioUsuarios {

    public static final int LARGO_MINIMO_CONTRASENA = 8;

    private final AlmacenDatos almacen;
    private final ServicioAsignacion asignacion;

    public ServicioUsuarios(AlmacenDatos almacen, ServicioAsignacion asignacion) {
        if (almacen == null || asignacion == null) {
            throw new IllegalArgumentException("El servicio necesita el almacén y la asignación");
        }
        this.almacen = almacen;
        this.asignacion = asignacion;
    }

    public Solicitante registrarSolicitante(String nombre, String apellido, String cedula, String usuarioRed,
                                            String contrasena, String idDepartamento) {
        validarContrasena(contrasena);
        UnidadOrganizativa departamento = almacen.getOrganigrama().obtenerUnidad(idDepartamento);
        if (departamento == null || departamento.getTipo() != TipoUnidad.DEPARTAMENTO) {
            throw new IllegalArgumentException("No existe el departamento: " + idDepartamento);
        }
        Solicitante solicitante = new Solicitante(generarId("SOL-"), nombre, apellido, cedula, usuarioRed, contrasena, departamento);
        almacen.agregarUsuario(solicitante);
        almacen.registrar(TipoAccion.REGISTRO_USUARIO, null, solicitante.getIdUsuario(),
                "Solicitante " + solicitante.getNombreCompleto() + " (" + departamento.getNombre() + ")");
        return solicitante;
    }

    public Asignatario registrarTecnico(String idAdmin, String nombre, String apellido, String cedula, String usuarioRed,
                                        String contrasena, Especialidad especialidad, String idAgenciaBase) {
        exigirAdministrador(idAdmin);
        validarContrasena(contrasena);
        UnidadOrganizativa agencia = almacen.getOrganigrama().obtenerUnidad(idAgenciaBase);
        if (agencia == null || agencia.getTipo() != TipoUnidad.AGENCIA) {
            throw new IllegalArgumentException("No existe la agencia: " + idAgenciaBase);
        }
        Asignatario tecnico = new Asignatario(generarId("TEC-"), nombre, apellido, cedula, usuarioRed, contrasena, especialidad, idAgenciaBase);
        almacen.agregarUsuario(tecnico);
        almacen.registrar(TipoAccion.REGISTRO_USUARIO, null, idAdmin,
                "Técnico " + tecnico.getNombreCompleto() + " (" + especialidad.getEtiqueta() + ", " + agencia.getNombre() + ")");
        asignacion.procesarColaGlobal();
        return tecnico;
    }

    public Administrador registrarAdministrador(String idAdmin, String nombre, String apellido, String cedula,
                                                String usuarioRed, String contrasena) {
        exigirAdministrador(idAdmin);
        validarContrasena(contrasena);
        Administrador admin = new Administrador(generarId("ADM-"), nombre, apellido, cedula, usuarioRed, contrasena);
        almacen.agregarUsuario(admin);
        almacen.registrar(TipoAccion.REGISTRO_USUARIO, null, idAdmin, "Administrador " + admin.getNombreCompleto());
        return admin;
    }

    public Administrador registrarPrimerAdministrador(String nombre, String apellido, String cedula,
                                                      String usuarioRed, String contrasena) {
        if (!listarPorRol(RolUsuario.ADMINISTRADOR).estaVacia()) {
            throw new IllegalStateException("Ya existe un administrador");
        }
        validarContrasena(contrasena);
        Administrador admin = new Administrador(generarId("ADM-"), nombre, apellido, cedula, usuarioRed, contrasena);
        almacen.agregarUsuario(admin);
        almacen.registrar(TipoAccion.REGISTRO_USUARIO, null, admin.getIdUsuario(), "Primer administrador");
        return admin;
    }

    public ResultadoInicioSesion iniciarSesion(String usuarioRed, String contrasena) {
        Usuario usuario = almacen.buscarUsuarioPorRed(usuarioRed);
        if (usuario == null) {
            almacen.registrar(TipoAccion.INICIO_SESION_FALLIDO, null, AccionAuditoria.ACTOR_SISTEMA,
                    "Usuario inexistente: " + (usuarioRed == null ? "" : usuarioRed.trim()));
            return new ResultadoInicioSesion(ResultadoAcceso.CONTRASENA_INCORRECTA, null, 0);
        }
        boolean estabaBloqueado = usuario.estaBloqueado();
        ResultadoAcceso resultado = usuario.autenticar(contrasena);
        if (resultado.esCorrecto()) {
            return new ResultadoInicioSesion(resultado, usuario, usuario.getIntentosRestantes());
        }
        if (!estabaBloqueado) {
            almacen.registrar(TipoAccion.INICIO_SESION_FALLIDO, null, usuario.getIdUsuario(), "Contraseña incorrecta");
            if (resultado == ResultadoAcceso.CUENTA_BLOQUEADA) {
                almacen.registrar(TipoAccion.CUENTA_BLOQUEADA, null, usuario.getIdUsuario(),
                        "Bloqueada tras " + Usuario.MAXIMO_INTENTOS_FALLIDOS + " intentos fallidos");
            }
        }
        return new ResultadoInicioSesion(resultado, null, usuario.getIntentosRestantes());
    }

    public void desbloquear(String idAdmin, String idUsuario) {
        exigirAdministrador(idAdmin);
        Usuario usuario = exigirUsuario(idUsuario);
        usuario.desbloquear();
        almacen.registrar(TipoAccion.CUENTA_DESBLOQUEADA, null, idAdmin, "Cuenta de " + usuario.getIdUsuario() + " desbloqueada");
    }

    public boolean cambiarContrasena(String idUsuario, String contrasenaActual, String contrasenaNueva) {
        validarContrasena(contrasenaNueva);
        return exigirUsuario(idUsuario).cambiarContrasena(contrasenaActual, contrasenaNueva);
    }

    public void restablecerContrasena(String idAdmin, String idUsuario, String contrasenaNueva) {
        exigirAdministrador(idAdmin);
        validarContrasena(contrasenaNueva);
        exigirUsuario(idUsuario).restablecerContrasena(contrasenaNueva);
        almacen.registrar(TipoAccion.CUENTA_DESBLOQUEADA, null, idAdmin, "Contraseña de " + idUsuario + " restablecida");
    }

    public void actualizarDatos(String idActor, String idUsuario, String nombre, String apellido, String cedula, String usuarioRed) {
        Usuario actor = exigirUsuario(idActor);
        if (!actor.getIdUsuario().equals(idUsuario) && actor.getRol() != RolUsuario.ADMINISTRADOR) {
            throw new SecurityException("Solo el propio usuario o un administrador pueden cambiar estos datos");
        }
        almacen.actualizarDatosUsuario(exigirUsuario(idUsuario), nombre, apellido, cedula, usuarioRed);
    }

    public void activarTecnico(String idAdmin, String idTecnico) {
        exigirAdministrador(idAdmin);
        Asignatario tecnico = exigirTecnico(idTecnico);
        tecnico.setActivo(true);
        asignacion.procesarColaGlobal();
    }

    public int desactivarTecnico(String idAdmin, String idTecnico) {
        exigirAdministrador(idAdmin);
        Asignatario tecnico = exigirTecnico(idTecnico);
        tecnico.setActivo(false);
        return asignacion.redistribuirTickets(tecnico, idAdmin).getTamanio();
    }

    public void eliminarUsuario(String idAdmin, String idUsuario) {
        exigirAdministrador(idAdmin);
        Usuario usuario = exigirUsuario(idUsuario);
        if (usuario.getIdUsuario().equals(idAdmin)) {
            throw new IllegalStateException("No puede eliminar su propia cuenta");
        }
        if (usuario.getRol() == RolUsuario.ADMINISTRADOR && listarPorRol(RolUsuario.ADMINISTRADOR).getTamanio() <= 1) {
            throw new IllegalStateException("No se puede eliminar al último administrador");
        }
        if (usuario instanceof Solicitante) {
            for (Ticket ticket : almacen.listarTickets()) {
                if (ticket.getSolicitante() == usuario && ticket.getEstado().esActivo()) {
                    throw new IllegalStateException("El solicitante tiene tickets en trámite (" + ticket.getCodigoTicket()
                            + "); cancélelos o espere a que se resuelvan");
                }
            }
        }
        if (usuario instanceof Asignatario) {
            Asignatario tecnico = (Asignatario) usuario;
            tecnico.setActivo(false);
            asignacion.redistribuirTickets(tecnico, idAdmin);
        }
        almacen.quitarUsuario(usuario);
        almacen.registrar(TipoAccion.ELIMINACION_USUARIO, null, idAdmin, usuario.getRol().getEtiqueta() + " " + usuario.getNombreCompleto());
    }

    public Usuario buscarPorId(String idUsuario) {
        return almacen.buscarUsuario(idUsuario);
    }

    public Usuario buscarPorUsuarioRed(String usuarioRed) {
        return almacen.buscarUsuarioPorRed(usuarioRed);
    }

    public ListaEnlazada<Usuario> listarTodos() {
        return almacen.listarUsuarios();
    }

    public ListaEnlazada<Usuario> listarPorRol(RolUsuario rol) {
        ListaEnlazada<Usuario> resultado = new ListaEnlazada<>();
        for (Usuario usuario : almacen.listarUsuarios()) {
            if (usuario.getRol() == rol) {
                resultado.agregar(usuario);
            }
        }
        return resultado;
    }

    public ListaEnlazada<Asignatario> listarTecnicos() {
        return almacen.listarTecnicos();
    }

    private Usuario exigirUsuario(String idUsuario) {
        Usuario usuario = almacen.buscarUsuario(idUsuario);
        if (usuario == null) {
            throw new IllegalArgumentException("No existe el usuario: " + idUsuario);
        }
        return usuario;
    }

    private Asignatario exigirTecnico(String idUsuario) {
        Usuario usuario = exigirUsuario(idUsuario);
        if (!(usuario instanceof Asignatario)) {
            throw new IllegalArgumentException("El usuario " + idUsuario + " no es un técnico de soporte");
        }
        return (Asignatario) usuario;
    }

    private void exigirAdministrador(String idUsuario) {
        Usuario usuario = almacen.buscarUsuario(idUsuario);
        if (usuario == null || usuario.getRol() != RolUsuario.ADMINISTRADOR) {
            throw new SecurityException("Solo un administrador puede hacer esto");
        }
    }

    private static void validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.length() < LARGO_MINIMO_CONTRASENA) {
            throw new IllegalArgumentException("La contraseña debe tener al menos " + LARGO_MINIMO_CONTRASENA + " caracteres");
        }
    }

    private String generarId(String prefijo) {
        int mayor = 0;
        for (Usuario usuario : almacen.listarUsuarios()) {
            String id = usuario.getIdUsuario().toUpperCase(Locale.ROOT);
            if (id.startsWith(prefijo)) {
                try {
                    mayor = Math.max(mayor, Integer.parseInt(id.substring(prefijo.length())));
                } catch (NumberFormatException e) {
                }
            }
        }
        return prefijo + String.format(Locale.ROOT, "%03d", mayor + 1);
    }

}
