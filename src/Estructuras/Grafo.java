package Estructuras;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Iterator;

public class Grafo<T> implements Serializable {

	private static final long serialVersionUID = 1L;

    private final boolean dirigido;

    private transient TablaHash<String, NodoGrafo<T>> porId;
    private transient ListaEnlazada<NodoGrafo<T>> vertices;
    private transient int arcos;

    public Grafo(boolean dirigido) {
        this.dirigido = dirigido;
        iniciarEstructuras();
    }

    private void iniciarEstructuras() {
        this.porId = new TablaHash<>();
        this.vertices = new ListaEnlazada<>();
        this.arcos = 0;
    }

    public boolean agregarVertice(String id, T dato) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El identificador del vértice no puede estar vacío");
        }
        if (porId.contiene(id)) {
            return false;
        }
        NodoGrafo<T> nodo = new NodoGrafo<>(id, dato, vertices.getTamanio());
        vertices.agregar(nodo);
        porId.insertar(id, nodo);
        return true;
    }

    public boolean eliminarVertice(String id) {
        NodoGrafo<T> nodo = (id == null) ? null : porId.obtener(id);
        if (nodo == null) {
            return false;
        }
        while (!nodo.salientes.estaVacia()) {
            Arista arista = nodo.salientes.obtenerPrimero();
            quitarArco(nodo, porId.obtener(arista.getDestinoId()));
        }
        while (!nodo.entrantes.estaVacia()) {
            Arista arista = nodo.entrantes.obtenerPrimero();
            quitarArco(porId.obtener(arista.getOrigenId()), nodo);
        }
        vertices.eliminarDato(nodo);
        porId.eliminar(id);
        renumerar();
        return true;
    }

    private void renumerar() {
        int indice = 0;
        for (NodoGrafo<T> nodo : vertices) {
            nodo.indice = indice++;
        }
    }

    public boolean contieneVertice(String id) {
        return id != null && porId.contiene(id);
    }

    public T obtenerDato(String id) {
        return nodo(id).dato;
    }

    public void reemplazarDato(String id, T dato) {
        nodo(id).dato = dato;
    }

    public int getCantidadVertices() {
        return vertices.getTamanio();
    }

    public int getCantidadAristas() {
        return dirigido ? arcos : arcos / 2;
    }

    public boolean esDirigido() {
        return dirigido;
    }

    public boolean estaVacio() {
        return vertices.estaVacia();
    }

    public ListaEnlazada<String> obtenerIds() {
        ListaEnlazada<String> ids = new ListaEnlazada<>();
        for (NodoGrafo<T> nodo : vertices) {
            ids.agregar(nodo.id);
        }
        return ids;
    }

    public ListaEnlazada<T> obtenerDatos() {
        ListaEnlazada<T> datos = new ListaEnlazada<>();
        for (NodoGrafo<T> nodo : vertices) {
            datos.agregar(nodo.dato);
        }
        return datos;
    }

    public void vaciar() {
        iniciarEstructuras();
    }

    public void agregarArista(String origenId, String destinoId, int peso) {
        NodoGrafo<T> origen = nodo(origenId);
        NodoGrafo<T> destino = nodo(destinoId);
        if (origen == destino) {
            throw new IllegalArgumentException("No se permite una arista de un vértice a sí mismo: " + origenId);
        }
        if (peso < 0) {
            throw new IllegalArgumentException("El peso no puede ser negativo: " + peso);
        }
        establecerArco(origen, destino, peso);
        if (!dirigido) {
            establecerArco(destino, origen, peso);
        }
    }

    public void agregarArista(String origenId, String destinoId) {
        agregarArista(origenId, destinoId, 1);
    }

    public boolean agregarAristaSinCiclo(String origenId, String destinoId) {
        exigirDirigido();
        NodoGrafo<T> origen = nodo(origenId);
        NodoGrafo<T> destino = nodo(destinoId);
        if (origen == destino || existeCamino(destinoId, origenId)) {
            return false;
        }
        establecerArco(origen, destino, 1);
        return true;
    }

    public boolean eliminarArista(String origenId, String destinoId) {
        NodoGrafo<T> origen = nodo(origenId);
        NodoGrafo<T> destino = nodo(destinoId);
        boolean existia = quitarArco(origen, destino);
        if (!dirigido) {
            existia |= quitarArco(destino, origen);
        }
        return existia;
    }

    public boolean existeArista(String origenId, String destinoId) {
        return buscarArco(nodo(origenId), destinoId) != null;
    }

    public int getPeso(String origenId, String destinoId) {
        Arista arista = buscarArco(nodo(origenId), destinoId);
        return (arista == null) ? -1 : arista.getPeso();
    }

    public ListaEnlazada<String> obtenerVecinos(String id, Direccion direccion) {
        NodoGrafo<T> nodo = nodo(id);
        ListaEnlazada<String> vecinos = new ListaEnlazada<>();
        for (Arista arista : adyacentes(nodo, direccion)) {
            vecinos.agregar(extremoOpuesto(arista, direccion).id);
        }
        return vecinos;
    }

    public ListaEnlazada<Arista> obtenerAristasSalientes(String id) {
        ListaEnlazada<Arista> copia = new ListaEnlazada<>();
        for (Arista arista : nodo(id).salientes) {
            copia.agregar(arista);
        }
        return copia;
    }

    public int getGradoSaliente(String id) {
        return nodo(id).salientes.getTamanio();
    }

    public int getGradoEntrante(String id) {
        return nodo(id).entrantes.getTamanio();
    }

    private void establecerArco(NodoGrafo<T> origen, NodoGrafo<T> destino, int peso) {
        Arista existente = buscarArco(origen, destino.id);
        if (existente != null) {
            existente.peso = peso;
            return;
        }
        Arista nueva = new Arista(origen.id, destino.id, peso);
        origen.salientes.agregar(nueva);
        destino.entrantes.agregar(nueva);
        arcos++;
    }

    private boolean quitarArco(NodoGrafo<T> origen, NodoGrafo<T> destino) {
        Arista arista = buscarArco(origen, destino.id);
        if (arista == null) {
            return false;
        }
        origen.salientes.eliminarDato(arista);
        destino.entrantes.eliminarDato(arista);
        arcos--;
        return true;
    }

    private Arista buscarArco(NodoGrafo<T> origen, String destinoId) {
        for (Arista arista : origen.salientes) {
            if (arista.getDestinoId().equals(destinoId)) {
                return arista;
            }
        }
        return null;
    }

    public ListaEnlazada<String> recorridoAnchura(String idInicio) {
        return recorridoAnchura(idInicio, Direccion.SALIENTE);
    }

    public ListaEnlazada<String> recorridoAnchura(String idInicio, Direccion direccion) {
        NodoGrafo<T> inicio = nodo(idInicio);
        boolean[] visitado = new boolean[vertices.getTamanio()];
        ListaEnlazada<String> orden = new ListaEnlazada<>();
        Cola<NodoGrafo<T>> pendientes = new Cola<>();

        visitado[inicio.indice] = true;
        pendientes.encolar(inicio);
        while (!pendientes.estaVacia()) {
            NodoGrafo<T> actual = pendientes.desencolar();
            orden.agregar(actual.id);
            for (Arista arista : adyacentes(actual, direccion)) {
                NodoGrafo<T> vecino = extremoOpuesto(arista, direccion);
                if (!visitado[vecino.indice]) {
                    visitado[vecino.indice] = true;
                    pendientes.encolar(vecino);
                }
            }
        }
        return orden;
    }

    public ListaEnlazada<String> recorridoProfundidad(String idInicio) {
        return recorridoProfundidad(idInicio, Direccion.SALIENTE);
    }

    public ListaEnlazada<String> recorridoProfundidad(String idInicio, Direccion direccion) {
        NodoGrafo<T> inicio = nodo(idInicio);
        boolean[] visitado = new boolean[vertices.getTamanio()];
        ListaEnlazada<String> orden = new ListaEnlazada<>();
        Pila<Iterator<Arista>> enCurso = new Pila<>();

        visitado[inicio.indice] = true;
        orden.agregar(inicio.id);
        enCurso.apilar(adyacentes(inicio, direccion).iterator());
        while (!enCurso.estaVacia()) {
            Iterator<Arista> aristas = enCurso.obtenerCima();
            if (!aristas.hasNext()) {
                enCurso.desapilar();
                continue;
            }
            NodoGrafo<T> vecino = extremoOpuesto(aristas.next(), direccion);
            if (!visitado[vecino.indice]) {
                visitado[vecino.indice] = true;
                orden.agregar(vecino.id);
                enCurso.apilar(adyacentes(vecino, direccion).iterator());
            }
        }
        return orden;
    }

    public boolean existeCamino(String idDesde, String idHasta) {
        NodoGrafo<T> desde = nodo(idDesde);
        NodoGrafo<T> hasta = nodo(idHasta);
        if (desde == hasta) {
            return true;
        }
        boolean[] visitado = new boolean[vertices.getTamanio()];
        Cola<NodoGrafo<T>> pendientes = new Cola<>();
        visitado[desde.indice] = true;
        pendientes.encolar(desde);
        while (!pendientes.estaVacia()) {
            NodoGrafo<T> actual = pendientes.desencolar();
            for (Arista arista : actual.salientes) {
                NodoGrafo<T> vecino = extremoOpuesto(arista, Direccion.SALIENTE);
                if (vecino == hasta) {
                    return true;
                }
                if (!visitado[vecino.indice]) {
                    visitado[vecino.indice] = true;
                    pendientes.encolar(vecino);
                }
            }
        }
        return false;
    }

    private static class EntradaDijkstra implements Comparable<EntradaDijkstra> {
        final int indice;
        final long distancia;

        EntradaDijkstra(int indice, long distancia) {
            this.indice = indice;
            this.distancia = distancia;
        }

        @Override
        public int compareTo(EntradaDijkstra otra) {
            return Long.compare(otra.distancia, this.distancia);
        }
    }

    public ResultadoDijkstra distanciasDesde(String idOrigen) {
        return dijkstra(nodo(idOrigen), null);
    }

    public Camino caminoMasCorto(String idOrigen, String idDestino) {
        NodoGrafo<T> origen = nodo(idOrigen);
        NodoGrafo<T> destino = nodo(idDestino);
        return dijkstra(origen, destino).getCamino(destino.id);
    }

    private ResultadoDijkstra dijkstra(NodoGrafo<T> origen, NodoGrafo<T> destino) {
        int cantidad = vertices.getTamanio();
        NodoGrafo<T>[] nodos = nodosPorIndice();
        String[] ids = new String[cantidad];
        long[] distancia = new long[cantidad];
        int[] predecesor = new int[cantidad];
        boolean[] cerrado = new boolean[cantidad];
        for (int i = 0; i < cantidad; i++) {
            ids[i] = nodos[i].id;
            distancia[i] = ResultadoDijkstra.INFINITO;
            predecesor[i] = -1;
        }

        distancia[origen.indice] = 0;
        ColaPrioridad<EntradaDijkstra> frontera = new ColaPrioridad<>();
        frontera.encolar(new EntradaDijkstra(origen.indice, 0));

        while (!frontera.estaVacia()) {
            int actual = frontera.desencolar().indice;
            if (cerrado[actual]) {
                continue;
            }
            cerrado[actual] = true;
            if (destino != null && actual == destino.indice) {
                break;
            }
            for (Arista arista : nodos[actual].salientes) {
                NodoGrafo<T> vecino = porId.obtener(arista.getDestinoId());
                if (cerrado[vecino.indice]) {
                    continue;
                }
                long nuevaDistancia = distancia[actual] + arista.getPeso();
                if (nuevaDistancia < distancia[vecino.indice]) {
                    distancia[vecino.indice] = nuevaDistancia;
                    predecesor[vecino.indice] = actual;
                    frontera.encolar(new EntradaDijkstra(vecino.indice, nuevaDistancia));
                }
            }
        }
        return new ResultadoDijkstra(origen.id, ids, distancia, predecesor);
    }

    public boolean tieneCiclo() {
        exigirDirigido();
        return ordenKahn().getTamanio() < vertices.getTamanio();
    }

    public ListaEnlazada<String> ordenTopologico() {
        exigirDirigido();
        ListaEnlazada<String> orden = ordenKahn();
        if (orden.getTamanio() < vertices.getTamanio()) {
            throw new IllegalStateException("El grafo tiene un ciclo: no existe un orden topológico");
        }
        return orden;
    }

    private ListaEnlazada<String> ordenKahn() {
        int[] gradoEntrada = new int[vertices.getTamanio()];
        Cola<NodoGrafo<T>> listos = new Cola<>();
        for (NodoGrafo<T> nodo : vertices) {
            gradoEntrada[nodo.indice] = nodo.entrantes.getTamanio();
            if (gradoEntrada[nodo.indice] == 0) {
                listos.encolar(nodo);
            }
        }
        ListaEnlazada<String> orden = new ListaEnlazada<>();
        while (!listos.estaVacia()) {
            NodoGrafo<T> actual = listos.desencolar();
            orden.agregar(actual.id);
            for (Arista arista : actual.salientes) {
                NodoGrafo<T> siguiente = porId.obtener(arista.getDestinoId());
                gradoEntrada[siguiente.indice]--;
                if (gradoEntrada[siguiente.indice] == 0) {
                    listos.encolar(siguiente);
                }
            }
        }
        return orden;
    }

    public RutaVisita rutaVecinoMasCercano(String idInicio, ListaEnlazada<String> idsPorVisitar) {
        nodo(idInicio);
        ListaEnlazada<String> pendientes = new ListaEnlazada<>();
        for (String id : idsPorVisitar) {
            nodo(id);
            if (!id.equals(idInicio) && !pendientes.contiene(id)) {
                pendientes.agregar(id);
            }
        }

        ListaEnlazada<String> paradas = new ListaEnlazada<>();
        long distanciaTotal = 0;
        String actual = idInicio;
        while (!pendientes.estaVacia()) {
            ResultadoDijkstra desdeActual = distanciasDesde(actual);
            int mejorPosicion = -1;
            long mejorDistancia = ResultadoDijkstra.INFINITO;
            int posicion = 0;
            for (String id : pendientes) {
                long distancia = desdeActual.getDistancia(id);
                if (distancia < mejorDistancia) {
                    mejorDistancia = distancia;
                    mejorPosicion = posicion;
                }
                posicion++;
            }
            if (mejorPosicion < 0) {
                break;
            }
            String siguiente = pendientes.eliminar(mejorPosicion);
            paradas.agregar(siguiente);
            distanciaTotal += mejorDistancia;
            actual = siguiente;
        }
        return new RutaVisita(idInicio, paradas, distanciaTotal, pendientes);
    }

    public ListaEnlazada<String> origenesComunes(ListaEnlazada<String> idsAfectados) {
        ListaEnlazada<String> distintos = new ListaEnlazada<>();
        for (String id : idsAfectados) {
            nodo(id);
            if (!distintos.contiene(id)) {
                distintos.agregar(id);
            }
        }
        ListaEnlazada<String> resultado = new ListaEnlazada<>();
        if (distintos.estaVacia()) {
            return resultado;
        }

        int cantidad = vertices.getTamanio();
        int[] cuantosLlegan = new int[cantidad];
        long[] sumaDeSaltos = new long[cantidad];
        for (String id : distintos) {
            int[] saltos = saltosDesde(nodo(id), Direccion.ENTRANTE);
            for (int i = 0; i < cantidad; i++) {
                if (saltos[i] >= 0) {
                    cuantosLlegan[i]++;
                    sumaDeSaltos[i] += saltos[i];
                }
            }
        }

        ListaEnlazada<Candidato> candidatos = new ListaEnlazada<>();
        for (NodoGrafo<T> nodo : vertices) {
            if (cuantosLlegan[nodo.indice] == distintos.getTamanio()) {
                candidatos.agregar(new Candidato(nodo.id, sumaDeSaltos[nodo.indice]));
            }
        }
        candidatos.ordenar((a, b) -> Long.compare(a.sumaDeSaltos, b.sumaDeSaltos));
        for (Candidato candidato : candidatos) {
            resultado.agregar(candidato.id);
        }
        return resultado;
    }

    private static class Candidato {
        final String id;
        final long sumaDeSaltos;

        Candidato(String id, long sumaDeSaltos) {
            this.id = id;
            this.sumaDeSaltos = sumaDeSaltos;
        }
    }

    private int[] saltosDesde(NodoGrafo<T> inicio, Direccion direccion) {
        int[] saltos = new int[vertices.getTamanio()];
        for (int i = 0; i < saltos.length; i++) {
            saltos[i] = -1;
        }
        Cola<NodoGrafo<T>> pendientes = new Cola<>();
        saltos[inicio.indice] = 0;
        pendientes.encolar(inicio);
        while (!pendientes.estaVacia()) {
            NodoGrafo<T> actual = pendientes.desencolar();
            for (Arista arista : adyacentes(actual, direccion)) {
                NodoGrafo<T> vecino = extremoOpuesto(arista, direccion);
                if (saltos[vecino.indice] < 0) {
                    saltos[vecino.indice] = saltos[actual.indice] + 1;
                    pendientes.encolar(vecino);
                }
            }
        }
        return saltos;
    }

    private NodoGrafo<T> nodo(String id) {
        NodoGrafo<T> nodo = (id == null) ? null : porId.obtener(id);
        if (nodo == null) {
            throw new IllegalArgumentException("No existe el vértice: " + id);
        }
        return nodo;
    }

    private void exigirDirigido() {
        if (!dirigido) {
            throw new IllegalStateException("Esta operación solo está disponible en grafos dirigidos");
        }
    }

    private ListaEnlazada<Arista> adyacentes(NodoGrafo<T> nodo, Direccion direccion) {
        return (direccion == Direccion.SALIENTE) ? nodo.salientes : nodo.entrantes;
    }

    private NodoGrafo<T> extremoOpuesto(Arista arista, Direccion direccion) {
        String id = (direccion == Direccion.SALIENTE) ? arista.getDestinoId() : arista.getOrigenId();
        return porId.obtener(id);
    }

    @SuppressWarnings("unchecked")
    private NodoGrafo<T>[] nodosPorIndice() {
        NodoGrafo<T>[] arreglo = (NodoGrafo<T>[]) new NodoGrafo<?>[vertices.getTamanio()];
        for (NodoGrafo<T> nodo : vertices) {
            arreglo[nodo.indice] = nodo;
        }
        return arreglo;
    }

    private void writeObject(ObjectOutputStream salida) throws IOException {
        salida.defaultWriteObject();
        salida.writeInt(vertices.getTamanio());
        for (NodoGrafo<T> nodo : vertices) {
            salida.writeObject(nodo.id);
            salida.writeObject(nodo.dato);
        }
        salida.writeInt(arcos);
        for (NodoGrafo<T> nodo : vertices) {
            for (Arista arista : nodo.salientes) {
                salida.writeObject(arista.getOrigenId());
                salida.writeObject(arista.getDestinoId());
                salida.writeInt(arista.getPeso());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void readObject(ObjectInputStream entrada) throws IOException, ClassNotFoundException {
        entrada.defaultReadObject();
        iniciarEstructuras();
        int cantidadVertices = entrada.readInt();
        for (int i = 0; i < cantidadVertices; i++) {
            String id = (String) entrada.readObject();
            T dato = (T) entrada.readObject();
            agregarVertice(id, dato);
        }
        int cantidadArcos = entrada.readInt();
        for (int i = 0; i < cantidadArcos; i++) {
            String origenId = (String) entrada.readObject();
            String destinoId = (String) entrada.readObject();
            int peso = entrada.readInt();
            establecerArco(nodo(origenId), nodo(destinoId), peso);
        }
    }
	
}
