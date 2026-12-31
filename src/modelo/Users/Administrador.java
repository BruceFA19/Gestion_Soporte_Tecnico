package modelo.Users;

import modelo.Enums.RolUsuario;

public class Administrador extends Usuario {

	private static final long serialVersionUID = 1L;

    public Administrador(String idUsuario, String nombre, String apellido, String cedula,
                         String usuarioRedBancaria, String contrasenaPlana) {
        super(idUsuario, nombre, apellido, cedula, usuarioRedBancaria, contrasenaPlana, RolUsuario.ADMINISTRADOR);
    }
	
}
