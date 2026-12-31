package Presentacion;

import modelo.Catalogo.ElementoCatalogo;
import modelo.Catalogo.TipoProblema;
import modelo.Catalogo.TipoServicio;
import modelo.Enums.Especialidad;
import modelo.Enums.EstadoTicket;
import modelo.Enums.RolUsuario;
import modelo.Organizacion.Equipo;
import modelo.Organizacion.UnidadOrganizativa;
import modelo.Tickets.FactoresPrioridad;
import modelo.Tickets.Ticket;
import modelo.Users.Asignatario;
import Servicios.AlmacenDatos;

public final class FabricaOpciones {

    private FabricaOpciones() {
    }

    public static ListaOpciones zonas(AlmacenDatos almacen) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (UnidadOrganizativa zona : almacen.getOrganigrama().listarPorTipo(modelo.Enums.TipoUnidad.ZONA)) {
            opciones.agregar(new OpcionLista(zona.getId(), zona.getNombre(), true));
        }
        return opciones;
    }

    public static ListaOpciones agenciasDeZona(AlmacenDatos almacen, String idZona) {
        return hijosDeUnidad(almacen, idZona, modelo.Enums.TipoUnidad.ZONA, true);
    }

    public static ListaOpciones departamentosDeAgencia(AlmacenDatos almacen, String idAgencia) {
        return hijosDeUnidad(almacen, idAgencia, modelo.Enums.TipoUnidad.AGENCIA, false);
    }

    public static ListaOpciones agencias(AlmacenDatos almacen) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (UnidadOrganizativa agencia : almacen.getOrganigrama().listarPorTipo(modelo.Enums.TipoUnidad.AGENCIA)) {
            opciones.agregar(agencia.getId(), agencia.getNombre());
        }
        return opciones;
    }

    private static ListaOpciones hijosDeUnidad(AlmacenDatos almacen, String idPadre, modelo.Enums.TipoUnidad tipoPadre, boolean hijosTienenHijos) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        UnidadOrganizativa padre = (idPadre == null || idPadre.isEmpty()) ? null : almacen.getOrganigrama().obtenerUnidad(idPadre);
        if (padre == null || padre.getTipo() != tipoPadre) {
            return opciones;
        }
        for (UnidadOrganizativa hijo : almacen.getOrganigrama().listarHijos(idPadre)) {
            String etiqueta = (hijo.getTipo() == modelo.Enums.TipoUnidad.DEPARTAMENTO)
                    ? hijo.getNombre() + " (criticidad " + hijo.getCriticidad() + ")" : hijo.getNombre();
            opciones.agregar(new OpcionLista(hijo.getId(), etiqueta, hijosTienenHijos));
        }
        return opciones;
    }

    public static ListaOpciones categoriasDelCatalogo(AlmacenDatos almacen) {
        return hijosDelCatalogo(almacen, modelo.Catalogo.Catalogo.ID_RAIZ);
    }

    public static ListaOpciones hijosDelCatalogo(AlmacenDatos almacen, String idGrupo) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        ElementoCatalogo grupo = (idGrupo == null || idGrupo.isEmpty()) ? null : almacen.getCatalogo().obtener(idGrupo);
        if (grupo == null || grupo.esSeleccionable()) {
            return opciones;
        }
        for (ElementoCatalogo hijo : almacen.getCatalogo().listarHijos(idGrupo)) {
            opciones.agregar(new OpcionLista(hijo.getId(), etiquetaDeCatalogo(hijo), !hijo.esSeleccionable()));
        }
        return opciones;
    }

    private static String etiquetaDeCatalogo(ElementoCatalogo elemento) {
        if (elemento instanceof TipoProblema) {
            return elemento.getNombre() + " (complejidad " + ((TipoProblema) elemento).getComplejidad() + ")";
        }
        if (elemento instanceof TipoServicio) {
            TipoServicio servicio = (TipoServicio) elemento;
            return elemento.getNombre() + " (" + servicio.getTiempoEntregaHoras() + " h"
                    + (servicio.isRequiereAprobacion() ? ", requiere aprobación)" : ")");
        }
        return elemento.getNombre();
    }

    public static ListaOpciones tiposDeProblema(AlmacenDatos almacen) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (TipoProblema tipo : almacen.getCatalogo().listarTiposProblema()) {
            opciones.agregar(tipo.getId(), almacen.getCatalogo().obtenerRuta(tipo.getId()));
        }
        return opciones;
    }

    public static ListaOpciones tiposDeServicio(AlmacenDatos almacen) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (TipoServicio tipo : almacen.getCatalogo().listarTiposServicio()) {
            opciones.agregar(tipo.getId(), almacen.getCatalogo().obtenerRuta(tipo.getId()));
        }
        return opciones;
    }

    public static ListaOpciones equiposDeAgencia(AlmacenDatos almacen, String idAgencia) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        if (idAgencia == null || idAgencia.isEmpty() || !almacen.getOrganigrama().existe(idAgencia)) {
            return opciones;
        }
        for (Equipo equipo : almacen.getInfraestructura().listarEquiposDeAgencia(idAgencia)) {
            opciones.agregar(equipo.getId(), equipo.getNombre() + " (" + equipo.getTipo().getEtiqueta() + ")");
        }
        return opciones;
    }

    public static ListaOpciones tecnicosActivos(AlmacenDatos almacen) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (Asignatario tecnico : almacen.listarTecnicos()) {
            if (tecnico.isActivo()) {
                opciones.agregar(tecnico.getIdUsuario(), etiquetaTecnico(tecnico));
            }
        }
        return opciones;
    }

    public static ListaOpciones tecnicosParaReasignar(AlmacenDatos almacen, Ticket ticket) {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (Asignatario tecnico : almacen.listarTecnicos()) {
            boolean elegible = tecnico.isActivo() && !tecnico.estaBloqueado() && tecnico.puedeAtender(ticket)
                    && !tecnico.equals(ticket.getAsignatario());
            if (elegible) {
                opciones.agregar(tecnico.getIdUsuario(), etiquetaTecnico(tecnico));
            }
        }
        return opciones;
    }

    private static String etiquetaTecnico(Asignatario tecnico) {
        return tecnico.getNombreCompleto() + " — " + tecnico.getEspecialidad().getEtiqueta() + " (carga " + tecnico.getCargaActiva() + ")";
    }

    public static ListaOpciones nivelesDeBloqueo() {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        opciones.agregar("1", "1 - Puedo seguir trabajando con normalidad");
        opciones.agregar("2", "2 - Trabajo con dificultad o no puedo hacer parte de mi trabajo");
        opciones.agregar("3", "3 - No puedo trabajar o no puedo atender a los clientes");
        return opciones;
    }

    public static ListaOpciones criticidades() {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (int valor = UnidadOrganizativa.CRITICIDAD_MINIMA; valor <= UnidadOrganizativa.CRITICIDAD_MAXIMA; valor++) {
            String nombre = (valor == 1) ? "baja" : (valor == 2) ? "media" : "alta";
            opciones.agregar(String.valueOf(valor), valor + " - " + nombre);
        }
        return opciones;
    }

    public static ListaOpciones especialidades() {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (Especialidad especialidad : Especialidad.values()) {
            opciones.agregar(especialidad.name(), especialidad.getEtiqueta());
        }
        return opciones;
    }

    public static ListaOpciones estados() {
        ListaOpciones opciones = new ListaOpciones();
        opciones.agregar("", "Todos los estados");
        for (EstadoTicket estado : EstadoTicket.values()) {
            opciones.agregar(estado.name(), estado.getEtiqueta());
        }
        return opciones;
    }

    public static ListaOpciones roles() {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (RolUsuario rol : RolUsuario.values()) {
            opciones.agregar(rol.name(), rol.getEtiqueta());
        }
        return opciones;
    }

    public static ListaOpciones unoATres() {
        ListaOpciones opciones = ListaOpciones.conSeleccione();
        for (int valor = FactoresPrioridad.MINIMO; valor <= FactoresPrioridad.MAXIMO; valor++) {
            opciones.agregar(String.valueOf(valor), String.valueOf(valor));
        }
        return opciones;
    }
}
