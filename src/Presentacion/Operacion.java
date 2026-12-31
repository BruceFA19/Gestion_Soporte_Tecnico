package Presentacion;

import java.io.IOException;

@FunctionalInterface
public interface Operacion<T> {

    T ejecutar() throws IOException;
}
