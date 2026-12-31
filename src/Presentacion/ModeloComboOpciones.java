package Presentacion;

import javax.swing.AbstractListModel;
import javax.swing.ComboBoxModel;

public class ModeloComboOpciones extends AbstractListModel<OpcionLista> implements ComboBoxModel<OpcionLista> {

    private static final long serialVersionUID = 1L;

    private transient ListaOpciones opciones;
    private transient OpcionLista seleccionada;

    public ModeloComboOpciones(ListaOpciones opciones) {
        if (opciones == null) {
            throw new IllegalArgumentException("El modelo necesita una lista de opciones");
        }
        this.opciones = opciones;
        this.seleccionada = (opciones.getCantidad() > 0) ? opciones.obtener(0) : null;
    }

    public void reemplazar(ListaOpciones nuevas) {
        if (nuevas == null) {
            throw new IllegalArgumentException("El modelo necesita una lista de opciones");
        }
        int anteriores = opciones.getCantidad();
        this.opciones = nuevas;
        this.seleccionada = (nuevas.getCantidad() > 0) ? nuevas.obtener(0) : null;
        if (anteriores > 0) {
            fireIntervalRemoved(this, 0, anteriores - 1);
        }
        if (nuevas.getCantidad() > 0) {
            fireIntervalAdded(this, 0, nuevas.getCantidad() - 1);
        }
    }

    public ListaOpciones getOpciones() {
        return opciones;
    }

    public String getIdSeleccionado() {
        return (seleccionada == null) ? "" : seleccionada.getId();
    }

    public boolean seleccionarPorId(String id) {
        OpcionLista opcion = opciones.buscarPorId(id);
        if (opcion == null) {
            return false;
        }
        setSelectedItem(opcion);
        return true;
    }

    @Override
    public int getSize() {
        return opciones.getCantidad();
    }

    @Override
    public OpcionLista getElementAt(int indice) {
        return opciones.obtener(indice);
    }

    @Override
    public void setSelectedItem(Object elemento) {
        if (elemento == null) {
            seleccionada = null;
        } else if (elemento instanceof OpcionLista && opciones.contiene(((OpcionLista) elemento).getId())) {
            seleccionada = opciones.buscarPorId(((OpcionLista) elemento).getId());
        } else {
            return;
        }
        fireContentsChanged(this, -1, -1);
    }

    @Override
    public Object getSelectedItem() {
        return seleccionada;
    }
}
