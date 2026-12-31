package Servicios;

import java.time.LocalDateTime;

public final class RegistroDeshacer {

    public enum Tipo {
        INICIO_ATENCION("Iniciar atención"),
        ESPERA_USUARIO("Poner en espera del usuario"),
        REANUDACION("Reanudar atención"),
        RESOLUCION("Resolver ticket"),
        REASIGNACION("Reasignar ticket");

        private final String etiqueta;

        Tipo(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        public String getEtiqueta() {
            return etiqueta;
        }
    }

    private final Tipo tipo;
    private final String codigoTicket;
    private final String idTecnico;
    private final String idTecnicoAnterior;
    private final LocalDateTime fecha;

    public RegistroDeshacer(Tipo tipo, String codigoTicket, String idTecnico, String idTecnicoAnterior, LocalDateTime fecha) {
        if (tipo == null || codigoTicket == null || idTecnico == null || fecha == null) {
            throw new IllegalArgumentException("El registro de deshacer necesita tipo, ticket, técnico y fecha");
        }
        this.tipo = tipo;
        this.codigoTicket = codigoTicket;
        this.idTecnico = idTecnico;
        this.idTecnicoAnterior = idTecnicoAnterior;
        this.fecha = fecha;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getCodigoTicket() {
        return codigoTicket;
    }

    public String getIdTecnico() {
        return idTecnico;
    }

    public String getIdTecnicoAnterior() {
        return idTecnicoAnterior;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getDescripcion() {
        return tipo.getEtiqueta() + " " + codigoTicket;
    }

    @Override
    public String toString() {
        return getDescripcion();
    }

}
