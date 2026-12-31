package Estructuras;

import java.io.Serializable;
import java.util.function.Predicate;

public class ArbolDecision<R> implements Serializable {
	
	private static final long serialVersionUID = 1L;

    private final NodoDecision<R> raiz;

    public ArbolDecision(NodoDecision<R> raiz) {
        if (raiz == null) {
            throw new IllegalArgumentException("El árbol de decisión necesita una raíz");
        }
        this.raiz = raiz;
    }

    public ResultadoDecision<R> evaluar(Predicate<String> respondedor) {
        ListaEnlazada<PasoDecision> pasos = new ListaEnlazada<>();
        NodoDecision<R> actual = raiz;
        while (!actual.esHoja()) {
            boolean respuesta = respondedor.test(actual.getId());
            pasos.agregar(new PasoDecision(actual.getId(), actual.getPregunta(), respuesta));
            actual = respuesta ? actual.getPorSi() : actual.getPorNo();
        }
        return new ResultadoDecision<>(actual.getResultado(), actual.getMotivo(), pasos);
    }

    public RecorridoDecision<R> iniciarRecorrido() {
        return new RecorridoDecision<>(raiz);
    }

    NodoDecision<R> getRaiz() {
        return raiz;
    }

    public int contarPreguntas() {
        return contarPreguntas(raiz);
    }

    private int contarPreguntas(NodoDecision<R> nodo) {
        if (nodo.esHoja()) {
            return 0;
        }
        return 1 + contarPreguntas(nodo.getPorSi()) + contarPreguntas(nodo.getPorNo());
    }

    public int contarResultados() {
        return contarResultados(raiz);
    }

    private int contarResultados(NodoDecision<R> nodo) {
        if (nodo.esHoja()) {
            return 1;
        }
        return contarResultados(nodo.getPorSi()) + contarResultados(nodo.getPorNo());
    }

    public int altura() {
        return altura(raiz);
    }

    private int altura(NodoDecision<R> nodo) {
        if (nodo.esHoja()) {
            return 0;
        }
        return 1 + Math.max(altura(nodo.getPorSi()), altura(nodo.getPorNo()));
    }

    public ListaEnlazada<String> listarPreguntas() {
        ListaEnlazada<String> ids = new ListaEnlazada<>();
        listarPreguntas(raiz, ids);
        return ids;
    }

    private void listarPreguntas(NodoDecision<R> nodo, ListaEnlazada<String> ids) {
        if (nodo.esHoja()) {
            return;
        }
        ids.agregar(nodo.getId());
        listarPreguntas(nodo.getPorSi(), ids);
        listarPreguntas(nodo.getPorNo(), ids);
    }
	
}
