package Presentacion;

import java.io.IOException;
import java.util.function.Function;

public final class ResultadoOperacion<T> {

    public static final int TIPO_INFORMACION = 1;
    public static final int TIPO_ERROR = 0;

    private final boolean exito;
    private final String mensaje;
    private final T dato;

    private ResultadoOperacion(boolean exito, String mensaje, T dato) {
        this.exito = exito;
        this.mensaje = (mensaje == null) ? "" : mensaje;
        this.dato = dato;
    }

    public static <T> ResultadoOperacion<T> exito(String mensaje, T dato) {
        return new ResultadoOperacion<>(true, mensaje, dato);
    }

    public static <T> ResultadoOperacion<T> exito(String mensaje) {
        return new ResultadoOperacion<>(true, mensaje, null);
    }

    public static <T> ResultadoOperacion<T> error(String mensaje) {
        return new ResultadoOperacion<>(false, mensaje, null);
    }

    public static <T> ResultadoOperacion<T> ejecutar(String mensajeExito, Operacion<T> operacion) {
        try {
            return exito(mensajeExito, operacion.ejecutar());
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            return error(e.getMessage() == null ? "No se pudo completar la operación" : e.getMessage());
        } catch (IOException e) {
            return error("Error de archivo: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
        }
    }

    public ResultadoOperacion<T> conMensaje(Function<ResultadoOperacion<T>, String> generador) {
        return exito ? new ResultadoOperacion<>(true, generador.apply(this), dato) : this;
    }

    public boolean isExito() {
        return exito;
    }

    public boolean isError() {
        return !exito;
    }

    public String getMensaje() {
        return mensaje;
    }

    public T getDato() {
        return dato;
    }

    public boolean tieneDato() {
        return dato != null;
    }

    public int getTipoMensaje() {
        return exito ? TIPO_INFORMACION : TIPO_ERROR;
    }

    public <U> ResultadoOperacion<U> comoError() {
        return error(mensaje);
    }

    @Override
    public String toString() {
        return (exito ? "OK: " : "ERROR: ") + mensaje;
    }
}
