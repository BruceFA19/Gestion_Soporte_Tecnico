package modelo.Enums;

public enum TipoAccion {

	CREACION_TICKET("Ticket creado"),
    ASIGNACION_AUTOMATICA("Ticket asignado automáticamente"),
    ENCOLADO_EN_ESPERA("Ticket en espera de técnico"),
    REASIGNACION("Ticket reasignado"),
    INICIO_ATENCION("Atención iniciada"),
    ESPERA_USUARIO("En espera del usuario"),
    RESOLUCION("Ticket resuelto"),
    CIERRE("Ticket cerrado"),
    REAPERTURA("Ticket reabierto"),
    CANCELACION("Ticket cancelado"),
    COMENTARIO("Comentario agregado"),
    APROBACION_REQUERIMIENTO("Requerimiento aprobado"),
    RECHAZO_REQUERIMIENTO("Requerimiento rechazado"),
    ESCALAMIENTO("Ticket escalado por SLA"),
    REGISTRO_USUARIO("Usuario registrado"),
    ELIMINACION_USUARIO("Usuario eliminado"),
    INICIO_SESION_FALLIDO("Intento de inicio de sesión fallido"),
    CUENTA_BLOQUEADA("Cuenta bloqueada"),
    CUENTA_DESBLOQUEADA("Cuenta desbloqueada"),
    DESHACER("Acción deshecha"),
    CAMBIO_ORGANIZACION("Cambio en la organización");

    private final String etiqueta;

    TipoAccion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
	
}
