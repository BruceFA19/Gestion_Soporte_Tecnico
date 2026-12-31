package Presentacion;

import modelo.Catalogo.TipoProblema;
import modelo.Catalogo.TipoServicio;
import modelo.Enums.NivelPrioridad;
import modelo.Organizacion.Equipo;
import modelo.Organizacion.ImpactoFalla;
import modelo.Tickets.FactoresPrioridad;
import modelo.Tickets.Incidencia.TicketIncidencia;
import modelo.Tickets.Requerimiento.TicketRequerimiento;
import modelo.Tickets.Ticket;
import modelo.Users.Solicitante;
import modelo.Users.Usuario;
import Servicios.ServicioAsignacion;
import Servicios.GestorSoporteBancario;
import Estructuras.ListaEnlazada;

public final class PrevisualizacionTicket {

    private final boolean completa;
    private final String resumen;
    private final String detalle;
    private final String tecnicoProbable;
    private final int alcance;
    private final int bloqueo;
    private final int criticidad;
    private final int complejidad;
    private final int puntaje;
    private final NivelPrioridad nivel;
    private final int plazoHoras;
    private final boolean requiereAprobacion;

    private PrevisualizacionTicket(boolean completa, String resumen, String detalle, String tecnicoProbable, int alcance, int bloqueo,
                                   int criticidad, int complejidad, int puntaje, NivelPrioridad nivel, int plazoHoras,
                                   boolean requiereAprobacion) {
        this.completa = completa;
        this.resumen = resumen;
        this.detalle = detalle;
        this.tecnicoProbable = tecnicoProbable;
        this.alcance = alcance;
        this.bloqueo = bloqueo;
        this.criticidad = criticidad;
        this.complejidad = complejidad;
        this.puntaje = puntaje;
        this.nivel = nivel;
        this.plazoHoras = plazoHoras;
        this.requiereAprobacion = requiereAprobacion;
    }

    private static PrevisualizacionTicket incompleta(String resumen) {
        return new PrevisualizacionTicket(false, resumen, "", "", 0, 0, 0, 0, 0, null, 0, false);
    }

    public static PrevisualizacionTicket deIncidencia(GestorSoporteBancario gestor, String idSolicitante, String idTipoProblema,
                                                      String idEquipo, String bloqueoTexto) {
        Usuario usuario = gestor.getAlmacen().buscarUsuario(idSolicitante);
        if (!(usuario instanceof Solicitante)) {
            return incompleta("Solo un solicitante puede reportar incidencias");
        }
        Solicitante solicitante = (Solicitante) usuario;
        Equipo equipo = (idEquipo == null || idEquipo.isEmpty()) ? null : gestor.getAlmacen().getInfraestructura().obtenerEquipo(idEquipo);
        if (equipo == null) {
            return incompleta("Elija el equipo afectado para calcular el impacto");
        }
        ImpactoFalla impacto = gestor.getAlmacen().getInfraestructura().analizarFalla(idEquipo);
        String textoImpacto = "Impacto: " + describirAgencias(impacto.getCantidadAgencias()) + " → alcance " + impacto.getAlcance();

        TipoProblema tipo = (idTipoProblema == null || idTipoProblema.isEmpty()) ? null : gestor.getAlmacen().getCatalogo().obtenerTipoProblema(idTipoProblema);
        if (tipo == null) {
            return incompleta(textoImpacto + " | Elija el tipo de problema");
        }
        if (Validadores.hayError(Validadores.validarBloqueo(bloqueoTexto))) {
            return incompleta(textoImpacto + " | Indique cuánto le impide trabajar (1 a 3)");
        }
        int nivelBloqueo = Validadores.leerEntero(bloqueoTexto);
        FactoresPrioridad factores = new FactoresPrioridad(impacto.getAlcance(), nivelBloqueo,
                solicitante.getCriticidadDepartamento(), tipo.getComplejidad());
        TicketIncidencia modelo = new TicketIncidencia(1, solicitante, "Previsualización", "Previsualización", tipo, equipo, factores,
                equipo.getNombre() + ": " + impacto.getDescripcion(), gestor.getAlmacen().ahora());
        return completa(gestor, modelo, textoImpacto + " → prioridad " + factores.getNivel().getEtiqueta().toUpperCase(),
                factores.getDetalle() + " | plazo " + factores.getHorasLimite() + " h", impacto.getAlcance(), nivelBloqueo,
                solicitante.getCriticidadDepartamento(), tipo.getComplejidad(), false);
    }

    public static PrevisualizacionTicket deRequerimiento(GestorSoporteBancario gestor, String idSolicitante, String idTipoServicio) {
        Usuario usuario = gestor.getAlmacen().buscarUsuario(idSolicitante);
        if (!(usuario instanceof Solicitante)) {
            return incompleta("Solo un solicitante puede pedir servicios");
        }
        Solicitante solicitante = (Solicitante) usuario;
        TipoServicio tipo = (idTipoServicio == null || idTipoServicio.isEmpty()) ? null : gestor.getAlmacen().getCatalogo().obtenerTipoServicio(idTipoServicio);
        if (tipo == null) {
            return incompleta("Elija el servicio que necesita");
        }
        TicketRequerimiento modelo = new TicketRequerimiento(1, solicitante, "Previsualización", "Previsualización", tipo, gestor.getAlmacen().ahora());
        String resumen = "Servicio: " + tipo.getNombre() + " → entrega en " + tipo.getTiempoEntregaHoras() + " h → "
                + (tipo.isRequiereAprobacion() ? "requiere aprobación" : "no requiere aprobación")
                + " → prioridad " + modelo.getNivelPrioridad().getEtiqueta().toUpperCase();
        String detalle = modelo.getJustificacionPrioridad();
        return completa(gestor, modelo, resumen, detalle, 0, 0, solicitante.getCriticidadDepartamento(), 0, tipo.isRequiereAprobacion());
    }

    private static PrevisualizacionTicket completa(GestorSoporteBancario gestor, Ticket modelo, String resumen, String detalle,
                                                   int alcance, int bloqueo, int criticidad, int complejidad, boolean requiereAprobacion) {
        ServicioAsignacion asignacion = gestor.getAsignacion();
        ListaEnlazada<ServicioAsignacion.Candidato> candidatos = asignacion.evaluarCandidatos(modelo);
        String tecnico = candidatos.estaVacia()
                ? "Ningún técnico disponible: quedará en la cola global"
                : candidatos.obtenerPrimero().getTecnico().getNombreCompleto() + " (" + candidatos.obtenerPrimero().getDetalle() + ")";
        long horas = java.time.Duration.between(modelo.getFechaCreacion(), modelo.getFechaLimiteResolucion()).toHours();
        return new PrevisualizacionTicket(true, resumen, detalle, tecnico, alcance, bloqueo, criticidad, complejidad,
                modelo.getPuntajePrioridad(), modelo.getNivelPrioridad(), (int) horas, requiereAprobacion);
    }

    private static String describirAgencias(int cantidad) {
        return cantidad + (cantidad == 1 ? " agencia" : " agencias");
    }

    public boolean isCompleta() { return completa; }
    public String getResumen() { return resumen; }
    public String getDetalle() { return detalle; }
    public String getTecnicoProbable() { return tecnicoProbable; }
    public int getAlcance() { return alcance; }
    public int getBloqueo() { return bloqueo; }
    public int getCriticidad() { return criticidad; }
    public int getComplejidad() { return complejidad; }
    public int getPuntaje() { return puntaje; }
    public NivelPrioridad getNivel() { return nivel; }
    public int getPlazoHoras() { return plazoHoras; }
    public boolean requiereAprobacion() { return requiereAprobacion; }

    @Override
    public String toString() {
        return resumen;
    }
}
