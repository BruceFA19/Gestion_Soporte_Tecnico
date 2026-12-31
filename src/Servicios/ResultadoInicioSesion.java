package Servicios;

import modelo.Enums.ResultadoAcceso;
import modelo.Users.Usuario;

public final class ResultadoInicioSesion {

    private final ResultadoAcceso resultado;
    private final Usuario usuario;
    private final int intentosRestantes;

    ResultadoInicioSesion(ResultadoAcceso resultado, Usuario usuario, int intentosRestantes) {
        this.resultado = resultado;
        this.usuario = usuario;
        this.intentosRestantes = intentosRestantes;
    }

    public ResultadoAcceso getResultado() {
        return resultado;
    }

    public boolean esCorrecto() {
        return resultado.esCorrecto();
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public int getIntentosRestantes() {
        return intentosRestantes;
    }

    public String getMensaje() {
        if (resultado == ResultadoAcceso.CONTRASENA_INCORRECTA && intentosRestantes > 0) {
            return resultado.getMensaje() + " (intentos restantes: " + intentosRestantes + ")";
        }
        return resultado.getMensaje();
    }

}
