package modelo.Enums;

public enum TipoUnidad {

	BANCO("Banco"),
    ZONA("Zona"),
    AGENCIA("Agencia"),
    DEPARTAMENTO("Departamento");

    private final String etiqueta;

    TipoUnidad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean puedeContener(TipoUnidad hijo) {
        switch (this) {
            case BANCO:
                return hijo == ZONA;
            case ZONA:
                return hijo == AGENCIA;
            case AGENCIA:
                return hijo == DEPARTAMENTO;
            default:
                return false;
        }
    }
	
}
