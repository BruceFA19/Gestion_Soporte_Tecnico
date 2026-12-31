package Presentacion;

import javax.swing.table.AbstractTableModel;

public class ModeloTablaDatos extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private transient TablaDatos datos;

    public ModeloTablaDatos(TablaDatos datos) {
        if (datos == null) {
            throw new IllegalArgumentException("El modelo necesita una tabla de datos");
        }
        this.datos = datos;
    }

    public void reemplazar(TablaDatos nuevos) {
        if (nuevos == null) {
            throw new IllegalArgumentException("El modelo necesita una tabla de datos");
        }
        this.datos = nuevos;
        fireTableStructureChanged();
    }

    public TablaDatos getDatos() {
        return datos;
    }

    public String getIdFila(int filaDelModelo) {
        return datos.getIdFila(filaDelModelo);
    }

    @Override
    public int getRowCount() {
        return datos.getCantidadFilas();
    }

    @Override
    public int getColumnCount() {
        return datos.getCantidadColumnas();
    }

    @Override
    public String getColumnName(int columna) {
        return datos.getNombreColumna(columna);
    }

    @Override
    public Object getValueAt(int fila, int columna) {
        return datos.getValor(fila, columna);
    }

    @Override
    public boolean isCellEditable(int fila, int columna) {
        return false;
    }

    @Override
    public Class<?> getColumnClass(int columna) {
        return String.class;
    }
}
