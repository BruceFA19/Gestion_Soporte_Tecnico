package Estructuras;

import java.io.Serializable;

public class NodoDecision<R> implements Serializable {

	private static final long serialVersionUID = 1L;

    private final String id;
    private final String pregunta;
    private final NodoDecision<R> porSi;
    private final NodoDecision<R> porNo;
    private final R resultado;
    private final String motivo;

    private NodoDecision(String id, String pregunta, NodoDecision<R> porSi, NodoDecision<R> porNo,
                         R resultado, String motivo) {
        this.id = id;
        this.pregunta = pregunta;
        this.porSi = porSi;
        this.porNo = porNo;
        this.resultado = resultado;
        this.motivo = motivo;
    }

    public static <R> NodoDecision<R> pregunta(String id, String texto, NodoDecision<R> siEsSi, NodoDecision<R> siEsNo) {
        if (id == null || id.isBlank() || texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("La pregunta necesita un id y un texto");
        }
        if (siEsSi == null || siEsNo == null) {
            throw new IllegalArgumentException("Una pregunta necesita sus dos caminos (Sí y No)");
        }
        return new NodoDecision<>(id, texto, siEsSi, siEsNo, null, null);
    }

    public static <R> NodoDecision<R> hoja(R resultado, String motivo) {
        if (resultado == null) {
            throw new IllegalArgumentException("La hoja necesita un resultado");
        }
        return new NodoDecision<>(null, null, null, null, resultado, motivo);
    }

    public boolean esHoja() {
        return porSi == null;
    }

    public String getId() {
        return id;
    }

    public String getPregunta() {
        return pregunta;
    }

    public NodoDecision<R> getPorSi() {
        return porSi;
    }

    public NodoDecision<R> getPorNo() {
        return porNo;
    }

    public R getResultado() {
        return resultado;
    }

    public String getMotivo() {
        return motivo;
    }
	
}
