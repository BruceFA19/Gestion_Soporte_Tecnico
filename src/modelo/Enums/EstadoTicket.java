package modelo.Enums;

public enum EstadoTicket {

	ABIERTO("Abierto"),
    ASIGNADO("Asignado"),
    EN_PROGRESO("En progreso"),
    EN_ESPERA_USUARIO("En espera del usuario"),
    RESUELTO("Resuelto"),
    CERRADO("Cerrado"),
    CANCELADO("Cancelado");

    private final String etiqueta;

    EstadoTicket(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esActivo() {
        return this == ABIERTO || this == ASIGNADO || this == EN_PROGRESO || this == EN_ESPERA_USUARIO;
    }

    public boolean esFinal() {
        return this == CERRADO || this == CANCELADO;
    }

    public boolean puedeCambiarA(EstadoTicket destino) {
        switch (this) {
            case ABIERTO:
                return destino == ASIGNADO || destino == CANCELADO;
            case ASIGNADO:
                return destino == EN_PROGRESO || destino == ABIERTO || destino == CANCELADO;
            case EN_PROGRESO:
                return destino == EN_ESPERA_USUARIO || destino == RESUELTO || destino == ASIGNADO || destino == ABIERTO;
            case EN_ESPERA_USUARIO:
                return destino == EN_PROGRESO || destino == ABIERTO || destino == CANCELADO;
            case RESUELTO:
                return destino == CERRADO || destino == EN_PROGRESO;
            default:
                return false;
        }
    }
	
}
