package Presentacion;

import Estructuras.ListaEnlazada;
import Estructuras.RutaVisita;
import modelo.Auditoria.AccionAuditoria;
import modelo.Enums.EstadoTicket;
import modelo.Enums.NivelPrioridad;
import modelo.Enums.TipoUnidad;
import modelo.Organizacion.UnidadOrganizativa;
import modelo.Reportes.ReporteSoporte;
import modelo.Tickets.Comentario;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import modelo.Users.Usuario;
import Servicios.AlmacenDatos;
import Servicios.EventoEscalamiento;
import Servicios.RegistroDeshacer;
import Servicios.ServicioAsignacion;
import Servicios.ServicioReportes;

public final class FabricaTablas {

    private FabricaTablas() {
    }

    public static TablaDatos tickets(ListaEnlazada<Ticket> tickets, AlmacenDatos almacen) {
        TablaDatos tabla = new TablaDatos("Código", "Tipo", "Título", "Estado", "Prioridad", "Solicitante", "Técnico", "Plazo");
        for (Ticket ticket : tickets) {
            tabla.agregarFila(ticket.getCodigoTicket(),
                    ticket.getCodigoTicket(),
                    ticket.getNombreTipo(),
                    ticket.getTitulo(),
                    ticket.getEstado().getEtiqueta(),
                    Formato.prioridad(ticket),
                    ticket.getSolicitante().getNombreCompleto(),
                    ticket.getAsignatario() == null ? (ticket.getEstado().esActivo() ? "En cola global" : Formato.SIN_DATO) : ticket.getAsignatario().getNombreCompleto(),
                    Formato.plazo(ticket, almacen.ahora()));
        }
        return tabla;
    }

    public static TablaDatos usuarios(ListaEnlazada<Usuario> usuarios) {
        TablaDatos tabla = new TablaDatos("Id", "Nombre", "Rol", "Usuario de red", "Cédula", "Estado");
        for (Usuario usuario : usuarios) {
            tabla.agregarFila(usuario.getIdUsuario(), usuario.getIdUsuario(), usuario.getNombreCompleto(), usuario.getRol().getEtiqueta(),
                    usuario.getUsuarioRedBancaria(), usuario.getCedula(), estadoDe(usuario));
        }
        return tabla;
    }

    private static String estadoDe(Usuario usuario) {
        if (usuario.estaBloqueado()) {
            return "Bloqueado";
        }
        if (usuario instanceof Asignatario && !((Asignatario) usuario).isActivo()) {
            return "Inactivo";
        }
        return "Activo";
    }

    public static TablaDatos tecnicos(ListaEnlazada<Asignatario> tecnicos, AlmacenDatos almacen) {
        TablaDatos tabla = new TablaDatos("Id", "Nombre", "Especialidad", "Agencia base", "Estado", "Carga activa", "Resueltos");
        for (Asignatario tecnico : tecnicos) {
            UnidadOrganizativa agencia = almacen.getOrganigrama().obtenerUnidad(tecnico.getIdAgenciaBase());
            tabla.agregarFila(tecnico.getIdUsuario(), tecnico.getIdUsuario(), tecnico.getNombreCompleto(), tecnico.getEspecialidad().getEtiqueta(),
                    agencia == null ? tecnico.getIdAgenciaBase() : agencia.getNombre(), estadoDe(tecnico),
                    String.valueOf(tecnico.getCargaActiva()), String.valueOf(tecnico.getCantidadResueltos()));
        }
        return tabla;
    }

    public static TablaDatos auditoria(ListaEnlazada<AccionAuditoria> acciones) {
        TablaDatos tabla = new TablaDatos("Fecha", "Acción", "Ticket", "Usuario", "Detalle");
        int numero = 1;
        for (AccionAuditoria accion : acciones) {
            tabla.agregarFila(String.valueOf(numero), Formato.fecha(accion.getFecha()), accion.getTipo().getEtiqueta(),
                    accion.getCodigoTicket() == null ? Formato.SIN_DATO : accion.getCodigoTicket(), accion.getIdUsuario(),
                    accion.getDetalle() == null ? "" : accion.getDetalle());
            numero++;
        }
        return tabla;
    }

    public static TablaDatos comentarios(Ticket ticket) {
        TablaDatos tabla = new TablaDatos("Fecha", "Autor", "Comentario");
        int numero = 1;
        for (Comentario comentario : ticket.getComentarios()) {
            tabla.agregarFila(String.valueOf(numero), Formato.fecha(comentario.getFechaCreacion()), comentario.getNombreAutor(), comentario.getTexto());
            numero++;
        }
        return tabla;
    }

    public static TablaDatos rendimiento(ListaEnlazada<ServicioReportes.RendimientoTecnico> rendimiento) {
        TablaDatos tabla = new TablaDatos("Técnico", "Carga activa", "Resueltos", "Cumplimiento SLA", "Resolución promedio");
        for (ServicioReportes.RendimientoTecnico fila : rendimiento) {
            tabla.agregarFila(fila.getTecnico().getIdUsuario(), fila.getTecnico().getNombreCompleto(), String.valueOf(fila.getCargaActiva()),
                    String.valueOf(fila.getResueltos()),
                    fila.getCumplimientoSla() < 0 ? "sin datos" : Formato.decimal(fila.getCumplimientoSla()) + " %",
                    fila.getTiempoPromedioResolucion() < 0 ? "sin datos" : Formato.duracion(Math.round(fila.getTiempoPromedioResolucion())));
        }
        return tabla;
    }

    public static TablaDatos candidatos(ListaEnlazada<ServicioAsignacion.Candidato> candidatos) {
        TablaDatos tabla = new TablaDatos("Técnico", "Traslado", "Carga", "Penalización", "Costo", "Detalle");
        for (ServicioAsignacion.Candidato candidato : candidatos) {
            tabla.agregarFila(candidato.getTecnico().getIdUsuario(), candidato.getTecnico().getNombreCompleto(),
                    candidato.isSinRuta() ? "sin ruta" : Formato.duracion(candidato.getMinutosTraslado()),
                    String.valueOf(candidato.getCarga()), String.valueOf(candidato.getPenalizacionEspecialidad()),
                    String.valueOf(candidato.getCosto()), candidato.getDetalle());
        }
        return tabla;
    }

    public static TablaDatos escalamientos(ListaEnlazada<EventoEscalamiento> eventos) {
        TablaDatos tabla = new TablaDatos("Ticket", "Escalado a", "Veces escalado", "Puntaje", "Fecha");
        for (EventoEscalamiento evento : eventos) {
            tabla.agregarFila(evento.getTicket().getCodigoTicket(), evento.getTicket().getCodigoTicket(), evento.getNombreNivelNuevo(),
                    String.valueOf(evento.getNivelNuevo()), evento.getPuntajeAnterior() + " → " + evento.getPuntajeNuevo(), Formato.fecha(evento.getFecha()));
        }
        return tabla;
    }

    public static TablaDatos deshacer(ListaEnlazada<RegistroDeshacer> registros) {
        TablaDatos tabla = new TablaDatos("Acción", "Ticket", "Fecha");
        int numero = 1;
        for (RegistroDeshacer registro : registros) {
            tabla.agregarFila(String.valueOf(numero), registro.getTipo().getEtiqueta(), registro.getCodigoTicket(), Formato.fecha(registro.getFecha()));
            numero++;
        }
        return tabla;
    }

    public static TablaDatos reporte(ReporteSoporte reporte) {
        TablaDatos tabla = new TablaDatos("Indicador", "Valor");
        fila(tabla, "Fecha del reporte", Formato.fecha(reporte.getFechaReporte()));
        fila(tabla, "Total de tickets", String.valueOf(reporte.getTotalTickets()));
        fila(tabla, "Incidencias", String.valueOf(reporte.getIncidencias()));
        fila(tabla, "Requerimientos", String.valueOf(reporte.getRequerimientos()));
        fila(tabla, "En trámite", String.valueOf(reporte.getActivos()));
        fila(tabla, "Vencidos", String.valueOf(reporte.getVencidos()));
        fila(tabla, "Escalados", String.valueOf(reporte.getEscalados()));
        fila(tabla, "Resueltos", String.valueOf(reporte.getTotalResueltos()));
        fila(tabla, "Cumplimiento del plazo (SLA)", reporte.getPorcentajeCumplimientoSla() < 0 ? "sin datos" : Formato.decimal(reporte.getPorcentajeCumplimientoSla()) + " %");
        fila(tabla, "Espera promedio", minutos(reporte.getTiempoPromedioEspera()));
        fila(tabla, "Atención promedio", minutos(reporte.getTiempoPromedioAtencion()));
        fila(tabla, "Resolución promedio", minutos(reporte.getTiempoPromedioResolucion()));
        for (EstadoTicket estado : EstadoTicket.values()) {
            fila(tabla, "Estado: " + estado.getEtiqueta(), String.valueOf(reporte.getCantidadPorEstado(estado)));
        }
        for (NivelPrioridad nivel : NivelPrioridad.values()) {
            fila(tabla, "Prioridad: " + nivel.getEtiqueta(), String.valueOf(reporte.getCantidadPorNivel(nivel)));
        }
        return tabla;
    }

    private static void fila(TablaDatos tabla, String indicador, String valor) {
        tabla.agregarFila(indicador, indicador, valor);
    }

    private static String minutos(double minutos) {
        return minutos < 0 ? "sin datos" : Formato.duracion(Math.round(minutos));
    }

    public static TablaDatos ruta(RutaVisita ruta, AlmacenDatos almacen) {
        TablaDatos tabla = new TablaDatos("Orden", "Agencia", "Código");
        tabla.agregarFila(ruta.getInicio(), "Inicio", nombreAgencia(ruta.getInicio(), almacen), ruta.getInicio());
        int orden = 1;
        for (String idAgencia : ruta.getParadas()) {
            tabla.agregarFila(idAgencia, String.valueOf(orden), nombreAgencia(idAgencia, almacen), idAgencia);
            orden++;
        }
        for (String idAgencia : ruta.getNoAlcanzables()) {
            tabla.agregarFila(idAgencia, "Sin ruta", nombreAgencia(idAgencia, almacen), idAgencia);
        }
        return tabla;
    }

    private static String nombreAgencia(String idAgencia, AlmacenDatos almacen) {
        UnidadOrganizativa agencia = almacen.getOrganigrama().obtenerUnidad(idAgencia);
        return agencia == null ? Formato.SIN_DATO : agencia.getNombre();
    }

    public static TablaDatos departamentos(AlmacenDatos almacen) {
        TablaDatos tabla = new TablaDatos("Id", "Departamento", "Agencia", "Criticidad");
        for (UnidadOrganizativa departamento : almacen.getOrganigrama().listarPorTipo(TipoUnidad.DEPARTAMENTO)) {
            UnidadOrganizativa agencia = almacen.getOrganigrama().obtenerAgencia(departamento.getId());
            tabla.agregarFila(departamento.getId(), departamento.getId(), departamento.getNombre(),
                    agencia == null ? Formato.SIN_DATO : agencia.getNombre(), String.valueOf(departamento.getCriticidad()));
        }
        return tabla;
    }
}
