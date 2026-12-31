package Servicios;

import Estructuras.ListaEnlazada;
import modelo.Enums.TipoUnidad;
import modelo.Organizacion.UnidadOrganizativa;
import modelo.Reportes.ReporteSoporte;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ServicioReportes {

    public static final class RendimientoTecnico {
        private final Asignatario tecnico;
        private final int cargaActiva;
        private final ReporteSoporte reporte;

        RendimientoTecnico(Asignatario tecnico, ReporteSoporte reporte) {
            this.tecnico = tecnico;
            this.cargaActiva = tecnico.getCargaActiva();
            this.reporte = reporte;
        }

        public Asignatario getTecnico() {
            return tecnico;
        }

        public int getCargaActiva() {
            return cargaActiva;
        }

        public int getResueltos() {
            return reporte.getTotalResueltos();
        }

        public double getCumplimientoSla() {
            return reporte.getPorcentajeCumplimientoSla();
        }

        public double getTiempoPromedioResolucion() {
            return reporte.getTiempoPromedioResolucion();
        }

        public ReporteSoporte getReporte() {
            return reporte;
        }
    }

    private final AlmacenDatos almacen;

    public ServicioReportes(AlmacenDatos almacen) {
        if (almacen == null) {
            throw new IllegalArgumentException("El servicio necesita el almacén de datos");
        }
        this.almacen = almacen;
    }

    public ReporteSoporte generarGeneral() {
        return new ReporteSoporte(almacen.listarTickets(), almacen.ahora());
    }

    public ReporteSoporte generarDeTecnico(String idTecnico) {
        ListaEnlazada<Ticket> propios = new ListaEnlazada<>();
        for (Ticket ticket : almacen.listarTickets()) {
            if (ticket.getAsignatario() != null && ticket.getAsignatario().getIdUsuario().equals(idTecnico)) {
                propios.agregar(ticket);
            }
        }
        return new ReporteSoporte(propios, almacen.ahora());
    }

    public ReporteSoporte generarDeUnidad(String idUnidad) {
        UnidadOrganizativa unidad = almacen.getOrganigrama().obtenerUnidad(idUnidad);
        if (unidad == null || unidad.getTipo() == TipoUnidad.DEPARTAMENTO) {
            throw new IllegalArgumentException("Indique un banco, una zona o una agencia: " + idUnidad);
        }
        ListaEnlazada<String> agencias = new ListaEnlazada<>();
        reunirAgencias(unidad, agencias);
        ListaEnlazada<Ticket> incluidos = new ListaEnlazada<>();
        for (Ticket ticket : almacen.listarTickets()) {
            UnidadOrganizativa agencia = null;
            try {
                agencia = almacen.getOrganigrama().obtenerAgencia(ticket.getSolicitante().getDepartamento().getId());
            } catch (IllegalArgumentException e) {
            }
            if (agencia != null && agencias.contiene(agencia.getId())) {
                incluidos.agregar(ticket);
            }
        }
        return new ReporteSoporte(incluidos, almacen.ahora());
    }

    private void reunirAgencias(UnidadOrganizativa unidad, ListaEnlazada<String> agencias) {
        if (unidad.getTipo() == TipoUnidad.AGENCIA) {
            agencias.agregar(unidad.getId());
            return;
        }
        for (UnidadOrganizativa hijo : almacen.getOrganigrama().listarHijos(unidad.getId())) {
            reunirAgencias(hijo, agencias);
        }
    }

    public ListaEnlazada<RendimientoTecnico> calcularRendimientoTecnicos() {
        ListaEnlazada<RendimientoTecnico> lista = new ListaEnlazada<>();
        for (Asignatario tecnico : almacen.listarTecnicos()) {
            lista.agregar(new RendimientoTecnico(tecnico, generarDeTecnico(tecnico.getIdUsuario())));
        }
        lista.ordenar((a, b) -> {
            if (a.getResueltos() != b.getResueltos()) {
                return Integer.compare(b.getResueltos(), a.getResueltos());
            }
            return a.getTecnico().getIdUsuario().compareTo(b.getTecnico().getIdUsuario());
        });
        return lista;
    }

    public void exportarATexto(ReporteSoporte reporte, Path destino) throws IOException {
        Files.write(destino, reporte.exportarResumenAFormatoTexto().getBytes(StandardCharsets.UTF_8));
    }

}
