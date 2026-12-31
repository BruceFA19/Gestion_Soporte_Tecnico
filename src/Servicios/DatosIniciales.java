package Servicios;

import modelo.Enums.Especialidad;
import modelo.Enums.TipoEquipo;
import modelo.Organizacion.Equipo;
import modelo.Organizacion.Infraestructura;
import modelo.Organizacion.Organigrama;
import modelo.Organizacion.RedAgencias;
import modelo.Catalogo.Catalogo;

public final class DatosIniciales {

    public static final String ID_BANCO = "BCO";
    public static final String USUARIO_ADMIN = "admin";
    public static final String CONTRASENA_ADMIN = "Admin2026";
    public static final String CONTRASENA_EJEMPLO = "Demo2026";

    private DatosIniciales() {
    }

    public static AlmacenDatos crearBase() {
        AlmacenDatos almacen = new AlmacenDatos(ID_BANCO, "Banco Andino");
        crearOrganigramaYRed(almacen);
        crearInfraestructura(almacen.getInfraestructura());
        crearCatalogo(almacen.getCatalogo());
        new ServicioUsuarios(almacen, new ServicioAsignacion(almacen)).registrarPrimerAdministrador(
                "Administrador", "del Sistema", "0000000000", USUARIO_ADMIN, CONTRASENA_ADMIN);
        return almacen;
    }

    public static void agregarUsuariosDeEjemplo(AlmacenDatos almacen) {
        ServicioUsuarios usuarios = new ServicioUsuarios(almacen, new ServicioAsignacion(almacen));
        String admin = usuarios.buscarPorUsuarioRed(USUARIO_ADMIN).getIdUsuario();
        usuarios.registrarTecnico(admin, "Carlos", "Mora", "0701000010", "cmora", CONTRASENA_EJEMPLO, Especialidad.HARDWARE, "AG-MACH");
        usuarios.registrarTecnico(admin, "Lucía", "Vera", "0701000028", "lvera", CONTRASENA_EJEMPLO, Especialidad.REDES, "AG-GYE");
        usuarios.registrarTecnico(admin, "Andrés", "Salazar", "0701000036", "asalazar", CONTRASENA_EJEMPLO, Especialidad.SOFTWARE, "AG-QUITO");
        usuarios.registrarTecnico(admin, "Marta", "Jiménez", "0701000044", "mjimenez", CONTRASENA_EJEMPLO, Especialidad.GENERAL, "AG-PINAS");
        usuarios.registrarSolicitante("Ana", "Torres", "0702000019", "atorres", CONTRASENA_EJEMPLO, "D-MACH-CAJAS");
        usuarios.registrarSolicitante("Luis", "Paredes", "0702000027", "lparedes", CONTRASENA_EJEMPLO, "D-QUITO-RRHH");
        usuarios.registrarSolicitante("Rosa", "Cabrera", "0702000035", "rcabrera", CONTRASENA_EJEMPLO, "D-PINAS-CRED");
    }

    private static void crearOrganigramaYRed(AlmacenDatos almacen) {
        Organigrama org = almacen.getOrganigrama();
        org.agregarZona(ID_BANCO, "Z-SUR", "Zona Sur");
        org.agregarZona(ID_BANCO, "Z-COSTA", "Zona Costa");
        org.agregarZona(ID_BANCO, "Z-SIERRA", "Zona Sierra");
        agregarAgencia(org, "Z-SUR", "MACH", "Machala");
        agregarAgencia(org, "Z-SUR", "PINAS", "Piñas");
        agregarAgencia(org, "Z-COSTA", "GYE", "Guayaquil");
        agregarAgencia(org, "Z-SIERRA", "QUITO", "Quito");
        agregarAgencia(org, "Z-SIERRA", "AMB", "Ambato");

        RedAgencias red = almacen.getRedAgencias();
        String[] agencias = {"AG-MACH", "AG-PINAS", "AG-GYE", "AG-QUITO", "AG-AMB"};
        for (String id : agencias) {
            red.agregarAgencia(id);
        }
        red.conectar("AG-MACH", "AG-PINAS", 75);
        red.conectar("AG-MACH", "AG-GYE", 180);
        red.conectar("AG-PINAS", "AG-GYE", 240);
        red.conectar("AG-GYE", "AG-AMB", 300);
        red.conectar("AG-GYE", "AG-QUITO", 420);
        red.conectar("AG-AMB", "AG-QUITO", 150);
    }

    private static void agregarAgencia(Organigrama org, String idZona, String codigo, String nombre) {
        String idAgencia = "AG-" + codigo;
        org.agregarAgencia(idZona, idAgencia, "Agencia " + nombre);
        org.agregarDepartamento(idAgencia, "D-" + codigo + "-CAJAS", "Cajas", 3);
        org.agregarDepartamento(idAgencia, "D-" + codigo + "-CRED", "Créditos", 2);
        org.agregarDepartamento(idAgencia, "D-" + codigo + "-RRHH", "Recursos Humanos", 1);
    }

    private static void crearInfraestructura(Infraestructura infra) {
        infra.agregarEquipo(new Equipo("SRV-CORE", "Servidor central bancario", TipoEquipo.SERVIDOR_CENTRAL, "AG-GYE"));
        String[][] agencias = {{"MACH", "Machala"}, {"PINAS", "Piñas"}, {"GYE", "Guayaquil"}, {"QUITO", "Quito"}, {"AMB", "Ambato"}};
        for (String[] agencia : agencias) {
            String c = agencia[0];
            String n = agencia[1];
            String idAgencia = "AG-" + c;
            infra.agregarEquipo(new Equipo("SW-" + c, "Switch " + n, TipoEquipo.SWITCH, idAgencia));
            infra.agregarEquipo(new Equipo("ATM-" + c, "Cajero automático " + n, TipoEquipo.CAJERO_AUTOMATICO, idAgencia));
            infra.agregarEquipo(new Equipo("POS-" + c, "Terminal POS " + n, TipoEquipo.TERMINAL_POS, idAgencia));
            infra.agregarEquipo(new Equipo("PC-" + c, "Estación de trabajo " + n, TipoEquipo.ESTACION_TRABAJO, idAgencia));
            infra.agregarEquipo(new Equipo("IMP-" + c, "Impresora " + n, TipoEquipo.IMPRESORA, idAgencia));
            infra.conectar("SRV-CORE", "SW-" + c);
            infra.conectar("SW-" + c, "ATM-" + c);
            infra.conectar("SW-" + c, "POS-" + c);
            infra.conectar("SW-" + c, "PC-" + c);
            infra.conectar("PC-" + c, "IMP-" + c);
        }
    }

    private static void crearCatalogo(Catalogo cat) {
        cat.agregarGrupo(Catalogo.ID_RAIZ, "G-HW", "Hardware");
        cat.agregarGrupo("G-HW", "G-HW-OF", "Equipos de oficina");
        cat.agregarTipoProblema("G-HW-OF", "P-MON", "Monitor sin imagen", 1, Especialidad.HARDWARE);
        cat.agregarTipoProblema("G-HW-OF", "P-IMP", "Impresora no imprime", 1, Especialidad.HARDWARE);
        cat.agregarTipoProblema("G-HW-OF", "P-ENC", "Equipo no enciende", 2, Especialidad.HARDWARE);
        cat.agregarGrupo("G-HW", "G-HW-FIN", "Equipos financieros");
        cat.agregarTipoProblema("G-HW-FIN", "P-ATM", "Cajero automático fuera de servicio", 3, Especialidad.HARDWARE);

        cat.agregarGrupo(Catalogo.ID_RAIZ, "G-RED", "Redes");
        cat.agregarTipoProblema("G-RED", "P-LENT", "Lentitud en la red", 2, Especialidad.REDES);
        cat.agregarTipoProblema("G-RED", "P-RED", "Sin conexión a la red", 3, Especialidad.REDES);

        cat.agregarGrupo(Catalogo.ID_RAIZ, "G-SOFT", "Software");
        cat.agregarGrupo("G-SOFT", "G-SOFT-BCA", "Sistema bancario");
        cat.agregarTipoProblema("G-SOFT-BCA", "P-SIS", "Error en el sistema bancario", 3, Especialidad.SOFTWARE);
        cat.agregarGrupo("G-SOFT", "G-SOFT-OF", "Aplicaciones de oficina");
        cat.agregarTipoProblema("G-SOFT-OF", "P-APP", "La aplicación se cierra sola", 2, Especialidad.SOFTWARE);
        cat.agregarTipoProblema("G-SOFT-OF", "P-ACT", "Actualización pendiente", 1, Especialidad.SOFTWARE);

        cat.agregarGrupo(Catalogo.ID_RAIZ, "G-SERV", "Requerimientos");
        cat.agregarTipoServicio("G-SERV", "S-MON", "Nuevo monitor", true, 72, Especialidad.HARDWARE);
        cat.agregarTipoServicio("G-SERV", "S-TON", "Insumos (tóner, papel)", false, 24, Especialidad.GENERAL);
        cat.agregarTipoServicio("G-SERV", "S-USR", "Alta de usuario del sistema", true, 48, Especialidad.SOFTWARE);
        cat.agregarTipoServicio("G-SERV", "S-SOF", "Instalación de software", true, 48, Especialidad.SOFTWARE);
    }

}
