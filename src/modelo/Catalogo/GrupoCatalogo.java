package modelo.Catalogo;

public class GrupoCatalogo extends ElementoCatalogo  {

	private static final long serialVersionUID = 1L;

    public GrupoCatalogo(String id, String nombre) {
        super(id, nombre);
    }

    @Override
    public boolean esSeleccionable() {
        return false;
    }
	
}
