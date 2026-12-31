package modelo.Enums;

public enum RolUsuario {

	SOLICITANTE("Solicitante"),
    ASIGNATARIO("Técnico de soporte"),
    ADMINISTRADOR("Administrador");

    private final String etiqueta;

    RolUsuario(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
	
}
