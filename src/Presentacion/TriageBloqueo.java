package Presentacion;

import Estructuras.ArbolDecision;
import Estructuras.NodoDecision;
import Estructuras.RecorridoDecision;

public final class TriageBloqueo {

    public static final String PREGUNTA_CLIENTES = "BLOQUEA_ATENCION";
    public static final String PREGUNTA_EMPLEADO = "BLOQUEA_TRABAJO";

    private TriageBloqueo() {
    }

    public static ArbolDecision<Integer> crearArbol() {
        NodoDecision<Integer> total = NodoDecision.hoja(3, "Bloqueo total: no se puede atender al cliente");
        NodoDecision<Integer> parcial = NodoDecision.hoja(2, "Bloqueo parcial: el empleado no puede trabajar");
        NodoDecision<Integer> ninguno = NodoDecision.hoja(1, "Sin bloqueo: hay una alternativa de trabajo");
        NodoDecision<Integer> pregunta2 = NodoDecision.pregunta(PREGUNTA_EMPLEADO, "¿La falla impide trabajar al empleado afectado?", parcial, ninguno);
        return new ArbolDecision<>(NodoDecision.pregunta(PREGUNTA_CLIENTES, "¿La falla impide atender a los clientes?", total, pregunta2));
    }

    public static RecorridoDecision<Integer> iniciar() {
        return crearArbol().iniciarRecorrido();
    }
}
