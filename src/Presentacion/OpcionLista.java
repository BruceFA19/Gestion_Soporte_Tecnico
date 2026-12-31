package Presentacion;

public final class OpcionLista {

    public static final OpcionLista NINGUNA = new OpcionLista("", "— Seleccione —", false);

    private final String id;
    private final String etiqueta;
    private final boolean categoria;

    public OpcionLista(String id, String etiqueta) {
        this(id, etiqueta, false);
    }

    public OpcionLista(String id, String etiqueta, boolean categoria) {
        if (id == null || etiqueta == null) {
            throw new IllegalArgumentException("La opción necesita identificador y etiqueta");
        }
        this.id = id;
        this.etiqueta = etiqueta;
        this.categoria = categoria;
    }

    public String getId() {
        return id;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esCategoria() {
        return categoria;
    }

    public boolean esNinguna() {
        return id.isEmpty();
    }

    @Override
    public boolean equals(Object otra) {
        return otra instanceof OpcionLista && ((OpcionLista) otra).id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
