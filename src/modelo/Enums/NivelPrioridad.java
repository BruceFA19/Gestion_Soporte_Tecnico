package modelo.Enums;

public enum NivelPrioridad {

	BAJA(1, "Baja", 72),
    MEDIA(2, "Media", 24),
    ALTA(3, "Alta", 6),
    CRITICA(4, "Crítica", 2);

    private final int valor;
    private final String etiqueta;
    private final int horasLimite;

    NivelPrioridad(int valor, String etiqueta, int horasLimite) {
        this.valor = valor;
        this.etiqueta = etiqueta;
        this.horasLimite = horasLimite;
    }

    public int getValor() {
        return valor;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public int getHorasLimite() {
        return horasLimite;
    }

    public static NivelPrioridad desdePuntaje(int puntaje) {
        if (puntaje >= 10) {
            return CRITICA;
        }
        if (puntaje >= 7) {
            return ALTA;
        }
        if (puntaje >= 4) {
            return MEDIA;
        }
        return BAJA;
    }
	
}
