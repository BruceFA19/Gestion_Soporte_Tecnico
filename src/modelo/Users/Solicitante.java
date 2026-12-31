package modelo.Users;

import modelo.Enums.RolUsuario;
import modelo.Enums.TipoUnidad;
import modelo.Organizacion.UnidadOrganizativa;

public class Solicitante extends Usuario{

	private static final long serialVersionUID = 1L;

    private UnidadOrganizativa departamento;

    public Solicitante(String idUsuario, String nombre, String apellido, String cedula,
                       String usuarioRedBancaria, String contrasenaPlana, UnidadOrganizativa departamento) {
        super(idUsuario, nombre, apellido, cedula, usuarioRedBancaria, contrasenaPlana, RolUsuario.SOLICITANTE);
        this.departamento = validarDepartamento(departamento);
    }

    private static UnidadOrganizativa validarDepartamento(UnidadOrganizativa departamento) {
        if (departamento == null || departamento.getTipo() != TipoUnidad.DEPARTAMENTO) {
            throw new IllegalArgumentException("El solicitante debe pertenecer a un departamento");
        }
        return departamento;
    }

    public UnidadOrganizativa getDepartamento() {
        return departamento;
    }

    public int getCriticidadDepartamento() {
        return departamento.getCriticidad();
    }

    public void setDepartamento(UnidadOrganizativa departamento) {
        this.departamento = validarDepartamento(departamento);
    }
	
}
