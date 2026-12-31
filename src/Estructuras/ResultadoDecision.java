package Estructuras;

import java.io.Serializable;

public class ResultadoDecision<R> implements Serializable {

	private static final long serialVersionUID = 1L;

    private final R resultado;
    private final String motivo;
    private final ListaEnlazada<PasoDecision> pasos;

    public ResultadoDecision(R resultado, String motivo, ListaEnlazada<PasoDecision> pasos) {
        this.resultado = resultado;
        this.motivo = motivo;
        this.pasos = pasos;
    }

    public R getResultado() {
        return resultado;
    }

    public String getMotivo() {
        return motivo;
    }

    public Iterable<PasoDecision> getPasos() {
        return pasos;
    }

    public int getCantidadPasos() {
        return pasos.getTamanio();
    }

    public String getExplicacion() {
        StringBuilder texto = new StringBuilder();
        for (PasoDecision paso : pasos) {
            texto.append(paso.toString()).append(" -> ");
        }
        texto.append(motivo == null ? "" : motivo);
        return texto.toString();
    }
	
}
