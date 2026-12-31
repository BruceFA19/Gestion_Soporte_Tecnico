package Presentacion;

public final class ListaOpciones {

    private OpcionLista[] opciones = new OpcionLista[8];
    private int cantidad = 0;

    public static ListaOpciones conSeleccione() {
        ListaOpciones lista = new ListaOpciones();
        lista.agregar(OpcionLista.NINGUNA);
        return lista;
    }

    public void agregar(OpcionLista opcion) {
        if (opcion == null) {
            throw new IllegalArgumentException("La opción no puede ser nula");
        }
        if (cantidad == opciones.length) {
            OpcionLista[] mas = new OpcionLista[cantidad * 2];
            for (int i = 0; i < cantidad; i++) {
                mas[i] = opciones[i];
            }
            opciones = mas;
        }
        opciones[cantidad] = opcion;
        cantidad++;
    }

    public void agregar(String id, String etiqueta) {
        agregar(new OpcionLista(id, etiqueta));
    }

    public int getCantidad() {
        return cantidad;
    }

    public int getCantidadReales() {
        int reales = 0;
        for (int i = 0; i < cantidad; i++) {
            if (!opciones[i].esNinguna()) {
                reales++;
            }
        }
        return reales;
    }

    public OpcionLista obtener(int posicion) {
        if (posicion < 0 || posicion >= cantidad) {
            throw new IndexOutOfBoundsException("Posición " + posicion + " fuera de rango (hay " + cantidad + ")");
        }
        return opciones[posicion];
    }

    public OpcionLista buscarPorId(String id) {
        for (int i = 0; i < cantidad; i++) {
            if (opciones[i].getId().equals(id)) {
                return opciones[i];
            }
        }
        return null;
    }

    public boolean contiene(String id) {
        return buscarPorId(id) != null;
    }

    public ModeloComboOpciones crearModelo() {
        return new ModeloComboOpciones(this);
    }

    @Override
    public String toString() {
        StringBuilder texto = new StringBuilder("[");
        for (int i = 0; i < cantidad; i++) {
            if (i > 0) {
                texto.append(", ");
            }
            texto.append(opciones[i].getId());
        }
        return texto.append("]").toString();
    }
}
