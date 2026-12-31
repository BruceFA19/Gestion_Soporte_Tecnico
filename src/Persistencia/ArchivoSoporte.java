package Persistencia;

import Servicios.AlmacenDatos;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ArchivoSoporte {

    private static final String CABECERA = "SOPORTE-BANCARIO";
    private static final int VERSION_FORMATO = 1;

    private final Path principal;
    private final Path respaldo;
    private final Path temporal;
    private boolean cargadoDesdeRespaldo;

    public ArchivoSoporte(Path ruta) {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta del archivo no puede ser nula");
        }
        this.principal = ruta;
        this.respaldo = ruta.resolveSibling(ruta.getFileName() + ".bak");
        this.temporal = ruta.resolveSibling(ruta.getFileName() + ".tmp");
    }

    public Path getRuta() {
        return principal;
    }

    public Path getRutaRespaldo() {
        return respaldo;
    }

    public boolean existe() {
        return Files.exists(principal) || Files.exists(respaldo);
    }

    public boolean seCargoDesdeRespaldo() {
        return cargadoDesdeRespaldo;
    }

    public void guardar(AlmacenDatos datos) throws IOException {
        if (datos == null) {
            throw new IllegalArgumentException("No hay datos que guardar");
        }
        Path carpeta = principal.toAbsolutePath().getParent();
        if (carpeta != null) {
            Files.createDirectories(carpeta);
        }
        try (ObjectOutputStream salida = new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(temporal)))) {
            salida.writeUTF(CABECERA);
            salida.writeInt(VERSION_FORMATO);
            salida.writeObject(datos);
        } catch (IOException e) {
            Files.deleteIfExists(temporal);
            throw e;
        }
        try {
            leer(temporal);
        } catch (IOException e) {
            Files.deleteIfExists(temporal);
            throw new IOException("El archivo guardado no se pudo volver a leer; se conserva la versión anterior: " + e.getMessage(), e);
        }
        if (Files.exists(principal)) {
            Files.move(principal, respaldo, StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            Files.move(temporal, principal, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporal, principal, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public AlmacenDatos cargar() throws IOException {
        cargadoDesdeRespaldo = false;
        IOException errorPrincipal = null;
        if (Files.exists(principal)) {
            try {
                return leer(principal);
            } catch (IOException e) {
                errorPrincipal = e;
            }
        }
        if (Files.exists(respaldo)) {
            try {
                AlmacenDatos datos = leer(respaldo);
                cargadoDesdeRespaldo = true;
                return datos;
            } catch (IOException e) {
                throw new IOException("No se pudo leer ni el archivo principal ni el respaldo: " + e.getMessage(), e);
            }
        }
        if (errorPrincipal != null) {
            throw errorPrincipal;
        }
        throw new IOException("No existe el archivo de datos: " + principal);
    }

    private AlmacenDatos leer(Path ruta) throws IOException {
        try (ObjectInputStream entrada = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(ruta)))) {
            if (!CABECERA.equals(entrada.readUTF())) {
                throw new IOException("El archivo " + ruta.getFileName() + " no es un archivo de datos del sistema");
            }
            int version = entrada.readInt();
            if (version != VERSION_FORMATO) {
                throw new IOException("Versión de archivo no soportada: " + version + " (se esperaba " + VERSION_FORMATO + ")");
            }
            Object contenido = entrada.readObject();
            if (!(contenido instanceof AlmacenDatos)) {
                throw new IOException("El archivo " + ruta.getFileName() + " no contiene los datos del sistema");
            }
            return (AlmacenDatos) contenido;
        } catch (ClassNotFoundException e) {
            throw new InvalidClassException("Clase desconocida en el archivo: " + e.getMessage());
        } catch (RuntimeException e) {
            throw new IOException("Archivo dañado: " + e, e);
        }
    }

}
