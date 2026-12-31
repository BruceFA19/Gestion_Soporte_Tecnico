package modelo.Reportes;

import Estructuras.ListaEnlazada;
import modelo.Enums.EstadoTicket;
import modelo.Enums.NivelPrioridad;
import modelo.Tickets.Incidencia.TicketIncidencia;
import modelo.Tickets.Ticket;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ReporteSoporte implements Serializable{

	private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Locale IDIOMA = Locale.forLanguageTag("es-EC");

    private final LocalDateTime fechaReporte;
    private final int totalTickets;
    private final int totalAtendidos;
    private final int totalResueltos;
    private final int resueltosEnPlazo;
    private final int activos;
    private final int vencidos;
    private final int escalados;
    private final int incidencias;
    private final int requerimientos;
    private final int[] porEstado;
    private final int[] porNivel;
    private final double tiempoPromedioEsperaMin;
    private final double tiempoPromedioAtencionMin;
    private final double tiempoPromedioResolucionMin;

    public ReporteSoporte(ListaEnlazada<Ticket> tickets, LocalDateTime fechaReporte) {
        if (tickets == null || fechaReporte == null) {
            throw new IllegalArgumentException("El reporte necesita la lista de tickets y la fecha");
        }
        this.fechaReporte = fechaReporte;
        this.porEstado = new int[EstadoTicket.values().length];
        this.porNivel = new int[NivelPrioridad.values().length];

        int total = 0, atendidos = 0, resueltos = 0, enPlazo = 0, activosContados = 0, vencidosContados = 0;
        int escaladosContados = 0, incidenciasContadas = 0, requerimientosContados = 0;
        long sumaEspera = 0, sumaAtencion = 0, sumaResolucion = 0;
        int conEspera = 0, conAtencion = 0, conResolucion = 0;

        for (Ticket ticket : tickets) {
            total++;
            porEstado[ticket.getEstado().ordinal()]++;
            porNivel[ticket.getNivelPrioridad().ordinal()]++;
            if (ticket instanceof TicketIncidencia) {
                incidenciasContadas++;
            } else {
                requerimientosContados++;
            }
            if (ticket.getFechaInicioAtencion() != null) {
                atendidos++;
            }
            if (ticket.getEstado().esActivo()) {
                activosContados++;
            }
            if (ticket.estaVencido(fechaReporte)) {
                vencidosContados++;
            }
            if (ticket.getNivelEscalamiento() > 0) {
                escaladosContados++;
            }
            if (ticket.fueResuelto()) {
                resueltos++;
                if (ticket.cumplioPlazo()) {
                    enPlazo++;
                }
                sumaResolucion += ticket.getTiempoResolucionMinutos();
                conResolucion++;
            }
            if (ticket.getTiempoEsperaMinutos() >= 0) {
                sumaEspera += ticket.getTiempoEsperaMinutos();
                conEspera++;
            }
            if (ticket.getTiempoAtencionMinutos() >= 0) {
                sumaAtencion += ticket.getTiempoAtencionMinutos();
                conAtencion++;
            }
        }
        this.totalTickets = total;
        this.totalAtendidos = atendidos;
        this.totalResueltos = resueltos;
        this.resueltosEnPlazo = enPlazo;
        this.activos = activosContados;
        this.vencidos = vencidosContados;
        this.escalados = escaladosContados;
        this.incidencias = incidenciasContadas;
        this.requerimientos = requerimientosContados;
        this.tiempoPromedioEsperaMin = promedio(sumaEspera, conEspera);
        this.tiempoPromedioAtencionMin = promedio(sumaAtencion, conAtencion);
        this.tiempoPromedioResolucionMin = promedio(sumaResolucion, conResolucion);
    }

    private static double promedio(long suma, int cantidad) {
        return (cantidad == 0) ? -1 : (double) suma / cantidad;
    }

    public LocalDateTime getFechaReporte() {
        return fechaReporte;
    }

    public int getTotalTickets() {
        return totalTickets;
    }

    public int getTotalTicketsAtendidos() {
        return totalAtendidos;
    }

    public int getTotalResueltos() {
        return totalResueltos;
    }

    public int getActivos() {
        return activos;
    }

    public int getVencidos() {
        return vencidos;
    }

    public int getEscalados() {
        return escalados;
    }

    public int getIncidencias() {
        return incidencias;
    }

    public int getRequerimientos() {
        return requerimientos;
    }

    public int getCantidadPorEstado(EstadoTicket estado) {
        return porEstado[estado.ordinal()];
    }

    public int getCantidadPorNivel(NivelPrioridad nivel) {
        return porNivel[nivel.ordinal()];
    }

    public double getPorcentajeCumplimientoSla() {
        return (totalResueltos == 0) ? -1 : 100.0 * resueltosEnPlazo / totalResueltos;
    }

    public double getTiempoPromedioEspera() {
        return tiempoPromedioEsperaMin;
    }

    public double getTiempoPromedioAtencion() {
        return tiempoPromedioAtencionMin;
    }

    public double getTiempoPromedioResolucion() {
        return tiempoPromedioResolucionMin;
    }

    public String getResumenTexto() {
        StringBuilder texto = new StringBuilder("REPORTE DE SOPORTE TÉCNICO");
        texto.append("\nFecha: ").append(fechaReporte.format(FORMATO));
        texto.append("\nTotal de tickets: ").append(totalTickets)
                .append(" (").append(incidencias).append(" incidencias, ").append(requerimientos).append(" requerimientos)");
        texto.append("\nEn trámite: ").append(activos).append(" | Vencidos: ").append(vencidos).append(" | Escalados: ").append(escalados);
        texto.append("\nResueltos: ").append(totalResueltos).append(" | Atendidos: ").append(totalAtendidos);
        texto.append("\nCumplimiento del plazo (SLA): ").append(formatearPorcentaje(getPorcentajeCumplimientoSla()));
        texto.append("\nTiempo promedio de espera: ").append(formatearMinutos(tiempoPromedioEsperaMin));
        texto.append("\nTiempo promedio de atención: ").append(formatearMinutos(tiempoPromedioAtencionMin));
        texto.append("\nTiempo promedio de resolución: ").append(formatearMinutos(tiempoPromedioResolucionMin));
        texto.append("\nPor estado:");
        for (EstadoTicket estado : EstadoTicket.values()) {
            texto.append("\n  ").append(estado.getEtiqueta()).append(": ").append(porEstado[estado.ordinal()]);
        }
        texto.append("\nPor prioridad:");
        for (NivelPrioridad nivel : NivelPrioridad.values()) {
            texto.append("\n  ").append(nivel.getEtiqueta()).append(": ").append(porNivel[nivel.ordinal()]);
        }
        return texto.toString();
    }

    public String exportarResumenAFormatoTexto() {
        return getResumenTexto();
    }

    private static String formatearPorcentaje(double porcentaje) {
        return (porcentaje < 0) ? "sin datos" : String.format(IDIOMA, "%.1f%%", porcentaje);
    }

    private static String formatearMinutos(double minutos) {
        if (minutos < 0) {
            return "sin datos";
        }
        long total = Math.round(minutos);
        return (total >= 60) ? (total / 60) + " h " + (total % 60) + " min" : total + " min";
    }
	
}
