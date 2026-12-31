package modelo.Organizacion;

import Estructuras.Grafo;
import Estructuras.ListaEnlazada;
import java.io.Serializable;

public class RedEscalamiento implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String NIVEL_1 = "N1";
    public static final String NIVEL_2 = "N2";
    public static final String ESPECIALISTA = "ESP";
    public static final String ADMINISTRADOR = "ADM";

    private final Grafo<String> grafo = new Grafo<>(true);

    public RedEscalamiento() {
        grafo.agregarVertice(NIVEL_1, "Nivel 1 (técnico asignado)");
        grafo.agregarVertice(NIVEL_2, "Nivel 2 (supervisor de soporte)");
        grafo.agregarVertice(ESPECIALISTA, "Especialista");
        grafo.agregarVertice(ADMINISTRADOR, "Administrador");
        grafo.agregarAristaSinCiclo(NIVEL_1, NIVEL_2);
        grafo.agregarAristaSinCiclo(NIVEL_2, ESPECIALISTA);
        grafo.agregarAristaSinCiclo(ESPECIALISTA, ADMINISTRADOR);
    }

    public ListaEnlazada<String> ordenDeNiveles() {
        return grafo.recorridoAnchura(NIVEL_1);
    }

    public int getCantidadNiveles() {
        return grafo.getCantidadVertices();
    }

    public int getNivelMaximo() {
        return grafo.getCantidadVertices() - 1;
    }

    public String getNombreNivel(int nivel) {
        return grafo.obtenerDato(idDelNivel(nivel));
    }

    public String getNombreSiguienteNivel(int nivel) {
        return (nivel >= getNivelMaximo()) ? null : getNombreNivel(nivel + 1);
    }

    public boolean esUltimoNivel(int nivel) {
        return nivel >= getNivelMaximo();
    }

    private String idDelNivel(int nivel) {
        if (nivel < 0 || nivel > getNivelMaximo()) {
            throw new IllegalArgumentException("Nivel de escalamiento fuera de rango: " + nivel);
        }
        int posicion = 0;
        for (String id : ordenDeNiveles()) {
            if (posicion == nivel) {
                return id;
            }
            posicion++;
        }
        throw new IllegalStateException("La red de escalamiento está incompleta");
    }

}
