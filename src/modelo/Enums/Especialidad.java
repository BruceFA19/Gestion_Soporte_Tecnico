package modelo.Enums;

public enum Especialidad {

	HARDWARE("Hardware"),
    REDES("Redes"),
    SOFTWARE("Software"),
    GENERAL("General");

    private final String etiqueta;

    Especialidad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean puedeAtender(Especialidad requerida) {
        return requerida == GENERAL || this == requerida || this == GENERAL;
    }
	
}
