package Servicios;

import Persistencia.ArchivoSoporte;
import java.io.IOException;
import java.nio.file.Path;

public class GestorSoporteBancario {

    private final AlmacenDatos almacen;
    private final ArchivoSoporte archivo;
    private final ServicioAsignacion asignacion;
    private final ServicioDeshacer deshacer;
    private final ServicioTickets tickets;
    private final ServicioUsuarios usuarios;
    private final ServicioSla sla;
    private final ServicioReportes reportes;
    private final ServicioOrganizacion organizacion;

    public GestorSoporteBancario(AlmacenDatos almacen, ArchivoSoporte archivo) {
        this(almacen, archivo, ServicioAsignacion.CARGA_MAXIMA_POR_DEFECTO);
    }

    public GestorSoporteBancario(AlmacenDatos almacen, ArchivoSoporte archivo, int cargaMaximaPorTecnico) {
        if (almacen == null) {
            throw new IllegalArgumentException("El gestor necesita el almacén de datos");
        }
        this.almacen = almacen;
        this.archivo = archivo;
        this.asignacion = new ServicioAsignacion(almacen, cargaMaximaPorTecnico);
        this.deshacer = new ServicioDeshacer(almacen);
        this.tickets = new ServicioTickets(almacen, asignacion, deshacer);
        this.usuarios = new ServicioUsuarios(almacen, asignacion);
        this.sla = new ServicioSla(almacen);
        this.reportes = new ServicioReportes(almacen);
        this.organizacion = new ServicioOrganizacion(almacen);
    }

    public static GestorSoporteBancario abrir(Path ruta) throws IOException {
        ArchivoSoporte archivo = new ArchivoSoporte(ruta);
        if (archivo.existe()) {
            return new GestorSoporteBancario(archivo.cargar(), archivo);
        }
        GestorSoporteBancario nuevo = new GestorSoporteBancario(DatosIniciales.crearBase(), archivo);
        nuevo.guardar();
        return nuevo;
    }

    public void guardar() throws IOException {
        if (archivo == null) {
            throw new IllegalStateException("Este gestor no tiene un archivo asociado");
        }
        archivo.guardar(almacen);
        almacen.marcarGuardado();
    }

    public boolean guardarSiHayCambios() throws IOException {
        if (!almacen.hayCambiosSinGuardar()) {
            return false;
        }
        guardar();
        return true;
    }

    public boolean hayCambiosSinGuardar() {
        return almacen.hayCambiosSinGuardar();
    }

    public boolean seCargoDesdeRespaldo() {
        return archivo != null && archivo.seCargoDesdeRespaldo();
    }

    public AlmacenDatos getAlmacen() {
        return almacen;
    }

    public ServicioUsuarios getUsuarios() {
        return usuarios;
    }

    public ServicioTickets getTickets() {
        return tickets;
    }

    public ServicioAsignacion getAsignacion() {
        return asignacion;
    }

    public ServicioSla getSla() {
        return sla;
    }

    public ServicioDeshacer getDeshacer() {
        return deshacer;
    }

    public ServicioOrganizacion getOrganizacion() {
        return organizacion;
    }

    public ServicioReportes getReportes() {
        return reportes;
    }

}
