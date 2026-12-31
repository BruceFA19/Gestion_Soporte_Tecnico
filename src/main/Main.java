package main;

import Persistencia.ArchivoSoporte;
import Presentacion.ControladorPresentacion;
import Servicios.DatosIniciales;
import Servicios.GestorSoporteBancario;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {

    private static final String ARCHIVO_DATOS = "datos_sistema.dat";

    public static void main(String[] args) throws IOException {
        Path ruta = Paths.get(ARCHIVO_DATOS);
        boolean primeraVez = !new ArchivoSoporte(ruta).existe();
        GestorSoporteBancario gestor = GestorSoporteBancario.abrir(ruta);
        if (primeraVez) {
            DatosIniciales.agregarUsuariosDeEjemplo(gestor.getAlmacen());
            gestor.guardar();
        }
        if (gestor.seCargoDesdeRespaldo()) {
            System.out.println("El archivo principal estaba dañado: se cargó la copia de respaldo.");
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> guardarAlSalir(gestor)));
        new VistaConsola(new ControladorPresentacion(gestor)).iniciar();
        guardarAlSalir(gestor);
    }

    private static void guardarAlSalir(GestorSoporteBancario gestor) {
        try {
            if (gestor.guardarSiHayCambios()) {
                System.out.println("Datos guardados en " + ARCHIVO_DATOS);
            }
        } catch (IOException e) {
            System.err.println("No se pudieron guardar los datos: " + e.getMessage());
        }
    }
}
