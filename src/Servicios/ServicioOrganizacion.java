package Servicios;

import Estructuras.ListaEnlazada;
import modelo.Enums.RolUsuario;
import modelo.Enums.TipoAccion;
import modelo.Enums.TipoUnidad;
import modelo.Organizacion.UnidadOrganizativa;
import modelo.Users.Usuario;

import java.text.Normalizer;

public class ServicioOrganizacion {

    private static final int LARGO_MAXIMO_CODIGO = 10;

    private final AlmacenDatos almacen;

    public ServicioOrganizacion(AlmacenDatos almacen) {
        if (almacen == null) {
            throw new IllegalArgumentException("El servicio necesita el almacén de datos");
        }
        this.almacen = almacen;
    }

    public UnidadOrganizativa crearDepartamento(String idAdmin, String idAgencia, String nombre, int criticidad) {
        exigirAdministrador(idAdmin);
        UnidadOrganizativa agencia = almacen.getOrganigrama().obtenerUnidad(idAgencia);
        if (agencia == null || agencia.getTipo() != TipoUnidad.AGENCIA) {
            throw new IllegalArgumentException("No existe la agencia: " + idAgencia);
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del departamento no puede estar vacío");
        }
        for (UnidadOrganizativa hermano : almacen.getOrganigrama().listarHijos(idAgencia)) {
            if (hermano.getNombre().equalsIgnoreCase(nombre.trim())) {
                throw new IllegalArgumentException("La agencia " + agencia.getNombre() + " ya tiene un departamento llamado \"" + hermano.getNombre() + "\"");
            }
        }
        String id = generarId(agencia, nombre);
        UnidadOrganizativa departamento = almacen.getOrganigrama().agregarDepartamento(idAgencia, id, nombre.trim(), criticidad);
        almacen.registrar(TipoAccion.CAMBIO_ORGANIZACION, null, idAdmin,
                "Departamento " + departamento.getNombre() + " (" + id + ") en " + agencia.getNombre() + ", criticidad " + criticidad);
        return departamento;
    }

    public void cambiarCriticidad(String idAdmin, String idDepartamento, int criticidad) {
        exigirAdministrador(idAdmin);
        UnidadOrganizativa departamento = almacen.getOrganigrama().obtenerUnidad(idDepartamento);
        if (departamento == null || departamento.getTipo() != TipoUnidad.DEPARTAMENTO) {
            throw new IllegalArgumentException("No existe el departamento: " + idDepartamento);
        }
        int anterior = departamento.getCriticidad();
        departamento.setCriticidad(criticidad);
        almacen.registrar(TipoAccion.CAMBIO_ORGANIZACION, null, idAdmin,
                "Criticidad de " + departamento.getNombre() + " (" + idDepartamento + "): " + anterior + " -> " + criticidad);
    }

    public ListaEnlazada<UnidadOrganizativa> listarZonas() {
        return almacen.getOrganigrama().listarPorTipo(TipoUnidad.ZONA);
    }

    public ListaEnlazada<UnidadOrganizativa> listarAgencias() {
        return almacen.getOrganigrama().listarPorTipo(TipoUnidad.AGENCIA);
    }

    public ListaEnlazada<UnidadOrganizativa> listarHijos(String idUnidad) {
        if (almacen.getOrganigrama().obtenerUnidad(idUnidad) == null) {
            throw new IllegalArgumentException("No existe la unidad: " + idUnidad);
        }
        return almacen.getOrganigrama().listarHijos(idUnidad);
    }

    private String generarId(UnidadOrganizativa agencia, String nombre) {
        String sufijoAgencia = agencia.getId().startsWith("AG-") ? agencia.getId().substring(3) : agencia.getId();
        String base = "D-" + sufijoAgencia + "-" + codigoDe(nombre);
        String id = base;
        int numero = 2;
        while (almacen.getOrganigrama().existe(id)) {
            id = base + "-" + numero;
            numero++;
        }
        return id;
    }

    private static String codigoDe(String nombre) {
        String sinTildes = Normalizer.normalize(nombre.trim(), Normalizer.Form.NFD);
        StringBuilder codigo = new StringBuilder();
        for (int i = 0; i < sinTildes.length() && codigo.length() < LARGO_MAXIMO_CODIGO; i++) {
            char c = Character.toUpperCase(sinTildes.charAt(i));
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
                codigo.append(c);
            }
        }
        return codigo.length() == 0 ? "DEP" : codigo.toString();
    }

    private void exigirAdministrador(String idUsuario) {
        Usuario usuario = almacen.buscarUsuario(idUsuario);
        if (usuario == null || usuario.getRol() != RolUsuario.ADMINISTRADOR) {
            throw new SecurityException("Solo un administrador puede hacer esto");
        }
    }
}
