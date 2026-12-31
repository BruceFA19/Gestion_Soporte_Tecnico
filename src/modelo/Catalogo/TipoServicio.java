package modelo.Catalogo;

import modelo.Enums.Especialidad;

public class TipoServicio extends ElementoCatalogo{

	private static final long serialVersionUID = 1L;

    private final boolean requiereAprobacion;
    private final int tiempoEntregaHoras;
    private final Especialidad especialidad;

    public TipoServicio(String id, String nombre, boolean requiereAprobacion, int tiempoEntregaHoras,
                        Especialidad especialidad) {
        super(id, nombre);
        if (tiempoEntregaHoras <= 0) {
            throw new IllegalArgumentException("El tiempo de entrega debe ser mayor que cero (recibido: " + tiempoEntregaHoras + ")");
        }
        if (especialidad == null) {
            throw new IllegalArgumentException("La especialidad no puede ser nula");
        }
        this.requiereAprobacion = requiereAprobacion;
        this.tiempoEntregaHoras = tiempoEntregaHoras;
        this.especialidad = especialidad;
    }

    public boolean isRequiereAprobacion() {
        return requiereAprobacion;
    }

    public int getTiempoEntregaHoras() {
        return tiempoEntregaHoras;
    }

    public Especialidad getEspecialidad() {
        return especialidad;
    }

    @Override
    public boolean esSeleccionable() {
    	return true;
    }
}
