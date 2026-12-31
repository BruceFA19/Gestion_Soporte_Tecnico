package modelo.Enums;

public enum TipoEquipo {

	SERVIDOR_CENTRAL("Servidor central"),
    SWITCH("Switch de red"),
    CAJERO_AUTOMATICO("Cajero automático"),
    TERMINAL_POS("Terminal POS"),
    ESTACION_TRABAJO("Estación de trabajo"),
    IMPRESORA("Impresora");

    private final String etiqueta;

    TipoEquipo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esCentral() {
        return this == SERVIDOR_CENTRAL;
    }
	
}
