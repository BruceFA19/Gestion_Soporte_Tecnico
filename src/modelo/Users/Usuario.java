package modelo.Users;

import modelo.Enums.ResultadoAcceso;
import modelo.Enums.RolUsuario;
import Utilidades.CifradoContrasena;
import java.io.Serializable;
import java.time.LocalDateTime;

public abstract class Usuario implements Serializable{

	private static final long serialVersionUID = 1L;

    public static final int MAXIMO_INTENTOS_FALLIDOS = 3;

    private final String idUsuario;
    private final RolUsuario rol;
    private String nombre;
    private String apellido;
    private String cedula;
    private String usuarioRedBancaria;
    private String contrasenaCifrada;
    private int intentosFallidos;
    private boolean bloqueado;
    private LocalDateTime bloqueadoDesde;
    public static final int MINUTOS_BLOQUEO = 15;

    protected Usuario(String idUsuario, String nombre, String apellido, String cedula,
                      String usuarioRedBancaria, String contrasenaPlana, RolUsuario rol) {
        if (rol == null) {
            throw new IllegalArgumentException("El rol no puede ser nulo");
        }
        this.idUsuario = noVacio(idUsuario, "El identificador de usuario");
        this.nombre = noVacio(nombre, "El nombre");
        this.apellido = noVacio(apellido, "El apellido");
        this.cedula = noVacio(cedula, "La cédula");
        this.usuarioRedBancaria = noVacio(usuarioRedBancaria, "El usuario de red");
        this.contrasenaCifrada = CifradoContrasena.cifrar(noVacio(contrasenaPlana, "La contraseña"));
        this.rol = rol;
        this.intentosFallidos = 0;
        this.bloqueado = false;
    }

    private static String noVacio(String valor, String nombreCampo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(nombreCampo + " no puede estar vacío");
        }
        return valor.trim();
    }

    public ResultadoAcceso autenticar(String contrasenaPlana) {
        //if (bloqueado) {
        //  return ResultadoAcceso.CUENTA_BLOQUEADA;
        //}

        if (bloqueado){
            boolean vencio = bloqueadoDesde != null && LocalDateTime.now().isAfter(bloqueadoDesde.plusMinutes(MINUTOS_BLOQUEO));
            if (vencio){
                desbloquear();
            }else{
                return ResultadoAcceso.CUENTA_BLOQUEADA;  
            }
        }

        if (CifradoContrasena.verificar(contrasenaPlana, contrasenaCifrada)) {
            intentosFallidos = 0;
            return ResultadoAcceso.CORRECTO;
        }
        intentosFallidos++;

        if (intentosFallidos >= MAXIMO_INTENTOS_FALLIDOS) {
            bloqueado = true;
            bloqueadoDesde = LocalDateTime.now();
            return ResultadoAcceso.CUENTA_BLOQUEADA;
        }
        return ResultadoAcceso.CONTRASENA_INCORRECTA;
    }

    public boolean estaBloqueado() {
        return bloqueado;
    }

    public int getIntentosRestantes() {
        return bloqueado ? 0 : MAXIMO_INTENTOS_FALLIDOS - intentosFallidos;
    }

    public void desbloquear() {
        bloqueado = false;
        bloqueadoDesde=null;
        intentosFallidos = 0;
    }

    public boolean cambiarContrasena(String contrasenaActual, String contrasenaNueva) {
        noVacio(contrasenaNueva, "La contraseña nueva");
        if (!CifradoContrasena.verificar(contrasenaActual, contrasenaCifrada)) {
            return false;
        }
        contrasenaCifrada = CifradoContrasena.cifrar(contrasenaNueva);
        return true;
    }

    public void restablecerContrasena(String contrasenaNueva) {
        contrasenaCifrada = CifradoContrasena.cifrar(noVacio(contrasenaNueva, "La contraseña nueva"));
        desbloquear();
    }

    public String getIdUsuario() {
        return idUsuario;
    }

    public RolUsuario getRol() {
        return rol;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public String getNombreCompleto() {
        return nombre + " " + apellido;
    }

    public String getCedula() {
        return cedula;
    }

    public String getUsuarioRedBancaria() {
        return usuarioRedBancaria;
    }

    public String getContrasenaCifrada() {
        return contrasenaCifrada;
    }

    public void actualizarDatos(String nombre, String apellido, String cedula, String usuarioRedBancaria) {
        String nuevoNombre = noVacio(nombre, "El nombre");
        String nuevoApellido = noVacio(apellido, "El apellido");
        String nuevaCedula = noVacio(cedula, "La cédula");
        String nuevoUsuarioRed = noVacio(usuarioRedBancaria, "El usuario de red");
        this.nombre = nuevoNombre;
        this.apellido = nuevoApellido;
        this.cedula = nuevaCedula;
        this.usuarioRedBancaria = nuevoUsuarioRed;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Usuario)) {
            return false;
        }
        return idUsuario.equals(((Usuario) otro).idUsuario);
    }

    @Override
    public int hashCode() {
        return idUsuario.hashCode();
    }

    @Override
    public String toString() {
        return getNombreCompleto();
    }
	
}
