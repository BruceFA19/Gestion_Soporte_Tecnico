package Presentacion;

public final class TablaDatos {

    private final String[] columnas;
    private String[][] filas;
    private String[] ids;
    private int cantidad;

    public TablaDatos(String... columnas) {
        if (columnas == null || columnas.length == 0) {
            throw new IllegalArgumentException("La tabla necesita al menos una columna");
        }
        this.columnas = columnas.clone();
        this.filas = new String[8][];
        this.ids = new String[8];
        this.cantidad = 0;
    }

    public void agregarFila(String id, String... celdas) {
        if (celdas == null || celdas.length != columnas.length) {
            throw new IllegalArgumentException("La fila debe tener " + columnas.length + " valores");
        }
        if (cantidad == filas.length) {
            String[][] masFilas = new String[cantidad * 2][];
            String[] masIds = new String[cantidad * 2];
            for (int i = 0; i < cantidad; i++) {
                masFilas[i] = filas[i];
                masIds[i] = ids[i];
            }
            filas = masFilas;
            ids = masIds;
        }
        String[] copia = new String[celdas.length];
        for (int i = 0; i < celdas.length; i++) {
            copia[i] = (celdas[i] == null) ? "" : celdas[i];
        }
        filas[cantidad] = copia;
        ids[cantidad] = id;
        cantidad++;
    }

    public int getCantidadColumnas() {
        return columnas.length;
    }

    public int getCantidadFilas() {
        return cantidad;
    }

    public boolean estaVacia() {
        return cantidad == 0;
    }

    public String getNombreColumna(int columna) {
        return columnas[columna];
    }

    public String getValor(int fila, int columna) {
        exigirFila(fila);
        return filas[fila][columna];
    }

    public String getIdFila(int fila) {
        exigirFila(fila);
        return ids[fila];
    }

    public int buscarFila(String id) {
        for (int i = 0; i < cantidad; i++) {
            if (ids[i] != null && ids[i].equals(id)) {
                return i;
            }
        }
        return -1;
    }

    public ModeloTablaDatos crearModelo() {
        return new ModeloTablaDatos(this);
    }

    private void exigirFila(int fila) {
        if (fila < 0 || fila >= cantidad) {
            throw new IndexOutOfBoundsException("Fila " + fila + " fuera de rango (hay " + cantidad + ")");
        }
    }
}
