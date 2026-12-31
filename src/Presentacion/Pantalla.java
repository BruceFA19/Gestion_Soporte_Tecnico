package Presentacion;

import Estructuras.ListaEnlazada;
import modelo.Enums.RolUsuario;

public enum Pantalla {

    INICIO_SESION("Iniciar sesión"),
    REGISTRO("Crear cuenta de solicitante"),

    MIS_TICKETS("Mis tickets", RolUsuario.SOLICITANTE),
    NUEVA_INCIDENCIA("Reportar una incidencia", RolUsuario.SOLICITANTE),
    NUEVO_REQUERIMIENTO("Solicitar un servicio", RolUsuario.SOLICITANTE),

    MI_TRABAJO("Mi trabajo", RolUsuario.ASIGNATARIO),
    MIS_RESUELTOS("Tickets que resolví", RolUsuario.ASIGNATARIO),

    APROBACIONES("Requerimientos por aprobar", RolUsuario.ADMINISTRADOR, RolUsuario.ASIGNATARIO),
    DETALLE_TICKET("Detalle del ticket", RolUsuario.SOLICITANTE, RolUsuario.ASIGNATARIO, RolUsuario.ADMINISTRADOR),

    TODOS_LOS_TICKETS("Todos los tickets", RolUsuario.ADMINISTRADOR),
    COLA_GLOBAL("Cola global (sin técnico)", RolUsuario.ADMINISTRADOR),
    SLA("Plazos y escalamientos", RolUsuario.ADMINISTRADOR),
    REPORTES("Reportes", RolUsuario.ADMINISTRADOR, RolUsuario.ASIGNATARIO),
    USUARIOS("Usuarios y técnicos", RolUsuario.ADMINISTRADOR),
    ORGANIZACION("Agencias y departamentos", RolUsuario.ADMINISTRADOR),
    AUDITORIA("Auditoría", RolUsuario.ADMINISTRADOR),

    CAMBIAR_CONTRASENA("Cambiar mi contraseña", RolUsuario.SOLICITANTE, RolUsuario.ASIGNATARIO, RolUsuario.ADMINISTRADOR);

    private final String etiqueta;
    private final RolUsuario[] roles;

    Pantalla(String etiqueta, RolUsuario... roles) {
        this.etiqueta = etiqueta;
        this.roles = roles;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esPublica() {
        return roles.length == 0;
    }

    public boolean permiteA(RolUsuario rol) {
        if (esPublica()) {
            return true;
        }
        for (RolUsuario permitido : roles) {
            if (permitido == rol) {
                return true;
            }
        }
        return false;
    }

    public static ListaEnlazada<Pantalla> paraRol(RolUsuario rol) {
        ListaEnlazada<Pantalla> lista = new ListaEnlazada<>();
        for (Pantalla pantalla : values()) {
            if (!pantalla.esPublica() && pantalla.permiteA(rol)) {
                lista.agregar(pantalla);
            }
        }
        return lista;
    }

    public static ListaOpciones opcionesParaRol(RolUsuario rol) {
        ListaOpciones opciones = new ListaOpciones();
        for (Pantalla pantalla : paraRol(rol)) {
            opciones.agregar(pantalla.name(), pantalla.etiqueta);
        }
        return opciones;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
