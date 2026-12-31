package Estructuras;

public class RecorridoDecision<R> {

	private final NodoDecision<R> raiz;
    private NodoDecision<R> actual;
    private final Pila<NodoDecision<R>> nodosVisitados;
    private final Pila<PasoDecision> pasos;

    RecorridoDecision(NodoDecision<R> raiz) {
        this.raiz = raiz;
        this.actual = raiz;
        this.nodosVisitados = new Pila<>();
        this.pasos = new Pila<>();
    }

    public boolean estaTerminado() {
        return actual.esHoja();
    }

    public String getPreguntaActual() {
        return estaTerminado() ? null : actual.getPregunta();
    }

    public String getIdPreguntaActual() {
        return estaTerminado() ? null : actual.getId();
    }

    public void responder(boolean respuestaSi) {
        if (estaTerminado()) {
            throw new IllegalStateException("El recorrido ya terminó; no hay más preguntas");
        }
        nodosVisitados.apilar(actual);
        pasos.apilar(new PasoDecision(actual.getId(), actual.getPregunta(), respuestaSi));
        actual = respuestaSi ? actual.getPorSi() : actual.getPorNo();
    }

    public boolean puedeRetroceder() {
        return !nodosVisitados.estaVacia();
    }

    public boolean retroceder() {
        if (nodosVisitados.estaVacia()) {
            return false;
        }
        actual = nodosVisitados.desapilar();
        pasos.desapilar();
        return true;
    }

    public void reiniciar() {
        actual = raiz;
        nodosVisitados.vaciar();
        pasos.vaciar();
    }

    public int getPreguntasRespondidas() {
        return pasos.getTamanio();
    }

    public R getResultado() {
        return estaTerminado() ? actual.getResultado() : null;
    }

    public String getMotivo() {
        return estaTerminado() ? actual.getMotivo() : null;
    }

    public ListaEnlazada<PasoDecision> getPasos() {
        ListaEnlazada<PasoDecision> lista = new ListaEnlazada<>();
        for (PasoDecision paso : pasos) {
            lista.agregarAlInicio(paso);
        }
        return lista;
    }

    public ResultadoDecision<R> obtenerResultadoFinal() {
        if (!estaTerminado()) {
            throw new IllegalStateException("Todavía hay preguntas sin responder");
        }
        return new ResultadoDecision<>(actual.getResultado(), actual.getMotivo(), getPasos());
    }
	
}
