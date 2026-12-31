package modelo.Enums;

public enum ResultadoAcceso {

	CORRECTO("Acceso concedido"),
    CONTRASENA_INCORRECTA("Usuario o contraseña incorrectos"),
    CUENTA_BLOQUEADA("La cuenta está bloqueada. Contacte al administrador");

    private final String mensaje;

    ResultadoAcceso(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getMensaje() {
        return mensaje;
    }

    public boolean esCorrecto() {
        return this == CORRECTO;
    }
	
}
