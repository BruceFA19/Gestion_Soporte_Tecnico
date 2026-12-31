package Estructuras;

import java.io.Serializable;

public class PasoDecision implements Serializable {

	private static final long serialVersionUID = 1L;

    private final String idPregunta;
    private final String pregunta;
    private final boolean respuesta;

    public PasoDecision(String idPregunta, String pregunta, boolean respuesta) {
        this.idPregunta = idPregunta;
        this.pregunta = pregunta;
        this.respuesta = respuesta;
    }

    public String getIdPregunta() {
        return idPregunta;
    }

    public String getPregunta() {
        return pregunta;
    }

    public boolean getRespuesta() {
        return respuesta;
    }

    public String getRespuestaTexto() {
        return respuesta ? "Sí" : "No";
    }

    @Override
    public String toString() {
        return pregunta + " " + getRespuestaTexto();
    }
	
}
