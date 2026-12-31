package main;

import Presentacion.ControladorPresentacion;
import Presentacion.FabricaOpciones;
import Presentacion.ListaOpciones;
import Presentacion.OpcionLista;
import Presentacion.Pantalla;
import Presentacion.PrevisualizacionTicket;
import Presentacion.ResultadoOperacion;
import Presentacion.TablaDatos;
import Presentacion.VistaDetalleTicket;
import Servicios.AlmacenDatos;
import modelo.Enums.RolUsuario;
import modelo.Tickets.Ticket;
import modelo.Users.Usuario;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class VistaConsola {

    private static final int ANCHO_CELDA = 22;
    private static final String GESTIONAR = "Código del ticket para gestionar (Enter para volver): ";
    private static final String[] ETIQUETAS_ACCION = {
        "Poner en espera", "Reanudar", "Resolver", "Cerrar (confirmar solución)", "Reabrir",
        "Cancelar", "Comentar", "Aprobar requerimiento", "Rechazar requerimiento", "Reasignar a otro técnico"
    };

    private final ControladorPresentacion control;
    private final BufferedReader entrada = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

    public VistaConsola(ControladorPresentacion control) {
        this.control = control;
    }

    public void iniciar() throws IOException {
        boolean seguir = true;
        while (seguir) {
            encabezado("SISTEMA DE SOPORTE TÉCNICO - ENTIDAD BANCARIA");
            System.out.println("1. Iniciar sesión");
            System.out.println("2. Crear cuenta de solicitante");
            System.out.println("3. Salir");
            switch (numero(3)) {
                case 1 -> iniciarSesion();
                case 2 -> registrarSolicitante();
                case 3 -> seguir = false;
                default -> { }
            }
        }
        System.out.println("Saliendo del sistema...");
    }

    private void iniciarSesion() throws IOException {
        String usuarioRed = pedir("Usuario de red: ");
        String contrasena = pedir("Contraseña: ");
        ResultadoOperacion<Usuario> resultado = control.iniciarSesion(usuarioRed, contrasena);
        mostrar(resultado);
        if (resultado.isExito()) {
            menuSesion();
        }
    }

    private void registrarSolicitante() throws IOException {
        encabezado("CREAR CUENTA DE SOLICITANTE");
        String nombre = pedir("Nombre: ");
        String apellido = pedir("Apellido: ");
        String cedula = pedir("Cédula: ");
        String usuarioRed = pedir("Usuario de red: ");
        String contrasena = pedir("Contraseña: ");
        String confirmacion = pedir("Repita la contraseña: ");
        String agencia = elegir("Agencia:", FabricaOpciones.agencias(control.getAlmacen()));
        if (agencia == null) {
            return;
        }
        String departamento = elegir("Departamento:", FabricaOpciones.departamentosDeAgencia(control.getAlmacen(), agencia));
        if (departamento == null) {
            return;
        }
        mostrar(control.registrarSolicitante(nombre, apellido, cedula, usuarioRed, contrasena, confirmacion, departamento));
    }

    private void menuSesion() throws IOException {
        while (control.haySesion()) {
            Usuario usuario = control.getUsuarioActual();
            encabezado("Bienvenido/a, " + usuario.getNombreCompleto() + " (" + usuario.getRol().getEtiqueta() + ")");
            Pantalla[] pantallas = pantallasDelRol(usuario.getRol());
            for (int i = 0; i < pantallas.length; i++) {
                System.out.println((i + 1) + ". " + pantallas[i].getEtiqueta());
            }
            int guardar = pantallas.length + 1;
            int deshacer = pantallas.length + 2;
            System.out.println(guardar + ". Guardar datos ahora");
            System.out.println(deshacer + ". Deshacer última acción");
            System.out.println("0. Cerrar sesión");
            int eleccion = numero(deshacer);
            if (eleccion == 0) {
                control.cerrarSesion();
                System.out.println("Sesión cerrada.");
            } else if (eleccion == guardar) {
                mostrar(control.guardar());
            } else if (eleccion == deshacer) {
                deshacerUltima();
            } else if (eleccion >= 1 && eleccion <= pantallas.length) {
                abrir(pantallas[eleccion - 1]);
            }
        }
    }

    private static Pantalla[] pantallasDelRol(RolUsuario rol) {
        int cantidad = 0;
        for (Pantalla pantalla : Pantalla.values()) {
            if (!pantalla.esPublica() && pantalla.permiteA(rol)) {
                cantidad++;
            }
        }
        Pantalla[] lista = new Pantalla[cantidad];
        int indice = 0;
        for (Pantalla pantalla : Pantalla.values()) {
            if (!pantalla.esPublica() && pantalla.permiteA(rol)) {
                lista[indice] = pantalla;
                indice++;
            }
        }
        return lista;
    }

    private void abrir(Pantalla pantalla) throws IOException {
        ResultadoOperacion<Pantalla> permiso = control.abrirPantalla(pantalla);
        if (!permiso.isExito()) {
            mostrar(permiso);
            return;
        }
        encabezado(pantalla.getEtiqueta());
        switch (pantalla) {
            case MIS_TICKETS -> {
                mostrarTabla(control.tablaMisTickets());
                pedirYGestionar(GESTIONAR);
            }
            case MI_TRABAJO -> menuMiTrabajo();
            case MIS_RESUELTOS -> {
                mostrarTabla(control.tablaMisResueltos());
                pedirYGestionar(GESTIONAR);
            }
            case APROBACIONES -> {
                mostrarTabla(control.tablaPorAprobar());
                pedirYGestionar(GESTIONAR);
            }
            case DETALLE_TICKET -> pedirYGestionar("Código del ticket (ej. TCK-001): ");
            case TODOS_LOS_TICKETS -> listarTodos();
            case COLA_GLOBAL -> {
                mostrarTabla(control.tablaColaGlobal());
                pedirYGestionar(GESTIONAR);
            }
            case SLA -> menuSla();
            case REPORTES -> mostrarReporte();
            case USUARIOS -> menuUsuarios();
            case ORGANIZACION -> menuOrganizacion();
            case AUDITORIA -> mostrarTabla(control.tablaAuditoria());
            case NUEVA_INCIDENCIA -> nuevaIncidencia();
            case NUEVO_REQUERIMIENTO -> nuevoRequerimiento();
            case CAMBIAR_CONTRASENA -> cambiarContrasena();
            default -> System.out.println("Pantalla no disponible en consola.");
        }
    }

    private void menuMiTrabajo() throws IOException {
        mostrarTabla(control.tablaMiTrabajo());
        System.out.println("1. Atender el siguiente ticket de mi lista");
        System.out.println("2. Gestionar un ticket (código)");
        System.out.println("3. Ver ruta de visitas a las agencias");
        System.out.println("0. Volver");
        switch (numero(3)) {
            case 1 -> {
                ResultadoOperacion<VistaDetalleTicket> atendido = control.atenderSiguiente();
                mostrar(atendido);
                if (atendido.isExito() && atendido.tieneDato()) {
                    gestionarTicket(atendido.getDato().getCodigo());
                }
            }
            case 2 -> pedirYGestionar("Código del ticket: ");
            case 3 -> mostrarTabla(control.tablaRutaDeVisitas());
            default -> { }
        }
    }

    private void listarTodos() throws IOException {
        String estado = elegir("Estado:", FabricaOpciones.estados());
        if (estado == null) {
            return;
        }
        String texto = pedir("Buscar texto (Enter para todos): ");
        mostrarTabla(control.tablaTodosLosTickets(estado, texto));
        pedirYGestionar(GESTIONAR);
    }

    private void menuSla() throws IOException {
        System.out.println("1. Revisar plazos y escalar los vencidos");
        System.out.println("2. Ver tickets vencidos");
        System.out.println("3. Ver tickets por vencer");
        System.out.println("0. Volver");
        switch (numero(3)) {
            case 1 -> mostrarTabla(control.revisarPlazos());
            case 2 -> mostrarTabla(control.tablaVencidos());
            case 3 -> mostrarTabla(control.tablaPorVencer(pedir("Horas hacia adelante (ej. 4): ")));
            default -> { }
        }
    }

    private void mostrarReporte() {
        ResultadoOperacion<String> reporte = control.reporteComoTexto("");
        if (reporte.isExito() && reporte.tieneDato()) {
            System.out.println(reporte.getDato());
        } else {
            mostrar(reporte);
        }
    }

    private void menuUsuarios() throws IOException {
        System.out.println("1. Ver usuarios");
        System.out.println("2. Ver técnicos");
        System.out.println("3. Registrar técnico");
        System.out.println("4. Activar técnico");
        System.out.println("5. Desactivar técnico");
        System.out.println("6. Desbloquear usuario");
        System.out.println("0. Volver");
        switch (numero(6)) {
            case 1 -> mostrarTabla(control.tablaUsuarios());
            case 2 -> mostrarTabla(control.tablaTecnicos());
            case 3 -> registrarTecnico();
            case 4 -> mostrar(control.activarTecnico(pedir("ID del técnico (ej. TEC-001): ")));
            case 5 -> mostrar(control.desactivarTecnico(pedir("ID del técnico: ")));
            case 6 -> mostrar(control.desbloquearUsuario(pedir("ID del usuario: ")));
            default -> { }
        }
    }

    private void registrarTecnico() throws IOException {
        String nombre = pedir("Nombre: ");
        String apellido = pedir("Apellido: ");
        String cedula = pedir("Cédula: ");
        String usuarioRed = pedir("Usuario de red: ");
        String contrasena = pedir("Contraseña inicial: ");
        String especialidad = elegir("Especialidad:", FabricaOpciones.especialidades());
        if (especialidad == null) {
            return;
        }
        String agencia = elegir("Agencia base:", FabricaOpciones.agencias(control.getAlmacen()));
        if (agencia == null) {
            return;
        }
        mostrar(control.registrarTecnico(nombre, apellido, cedula, usuarioRed, contrasena, especialidad, agencia));
    }

    private void menuOrganizacion() throws IOException {
        System.out.println("1. Ver departamentos");
        System.out.println("2. Crear departamento");
        System.out.println("3. Cambiar criticidad de un departamento");
        System.out.println("0. Volver");
        switch (numero(3)) {
            case 1 -> mostrarTabla(control.tablaDepartamentos());
            case 2 -> crearDepartamento();
            case 3 -> cambiarCriticidad();
            default -> { }
        }
    }

    private void crearDepartamento() throws IOException {
        String agencia = elegir("Agencia:", FabricaOpciones.agencias(control.getAlmacen()));
        if (agencia == null) {
            return;
        }
        String nombre = pedir("Nombre del departamento: ");
        String criticidad = elegir("Criticidad:", FabricaOpciones.criticidades());
        if (criticidad == null) {
            return;
        }
        mostrar(control.crearDepartamento(agencia, nombre, criticidad));
    }

    private void cambiarCriticidad() throws IOException {
        String agencia = elegir("Agencia:", FabricaOpciones.agencias(control.getAlmacen()));
        if (agencia == null) {
            return;
        }
        String departamento = elegir("Departamento:", FabricaOpciones.departamentosDeAgencia(control.getAlmacen(), agencia));
        if (departamento == null) {
            return;
        }
        String criticidad = elegir("Nueva criticidad:", FabricaOpciones.criticidades());
        if (criticidad == null) {
            return;
        }
        mostrar(control.cambiarCriticidad(departamento, criticidad));
    }

    private void nuevaIncidencia() throws IOException {
        AlmacenDatos almacen = control.getAlmacen();
        String tipo = elegir("Tipo de problema:", FabricaOpciones.tiposDeProblema(almacen));
        if (tipo == null) {
            return;
        }
        String agencia = elegir("Agencia donde ocurre:", FabricaOpciones.agencias(almacen));
        if (agencia == null) {
            return;
        }
        String equipo = elegir("Equipo afectado:", FabricaOpciones.equiposDeAgencia(almacen, agencia));
        if (equipo == null) {
            return;
        }
        String bloqueo = elegir("Nivel de bloqueo:", FabricaOpciones.nivelesDeBloqueo());
        if (bloqueo == null) {
            return;
        }
        PrevisualizacionTicket vista = control.previsualizarIncidencia(tipo, equipo, bloqueo);
        System.out.println(vista.getResumen());
        System.out.println("Técnico probable: " + vista.getTecnicoProbable());
        String titulo = pedir("Título: ");
        String descripcion = pedir("Descripción: ");
        mostrar(control.crearIncidencia(tipo, equipo, bloqueo, titulo, descripcion));
    }

    private void nuevoRequerimiento() throws IOException {
        String servicio = elegir("Servicio solicitado:", FabricaOpciones.tiposDeServicio(control.getAlmacen()));
        if (servicio == null) {
            return;
        }
        System.out.println(control.previsualizarRequerimiento(servicio).getResumen());
        String titulo = pedir("Título: ");
        String descripcion = pedir("Descripción: ");
        mostrar(control.crearRequerimiento(servicio, titulo, descripcion));
    }

    private void cambiarContrasena() throws IOException {
        String actual = pedir("Contraseña actual: ");
        String nueva = pedir("Nueva contraseña: ");
        String confirmacion = pedir("Repita la nueva contraseña: ");
        mostrar(control.cambiarMiContrasena(actual, nueva, confirmacion));
    }

    private void gestionarTicket(String codigo) throws IOException {
        ResultadoOperacion<VistaDetalleTicket> consulta = control.verTicket(codigo);
        if (!consulta.isExito() || !consulta.tieneDato()) {
            mostrar(consulta);
            return;
        }
        VistaDetalleTicket vista = consulta.getDato();
        System.out.println();
        System.out.println(vista.toTextoCompleto());
        boolean[] permitidas = {
            vista.puedePonerEnEspera(), vista.puedeReanudar(), vista.puedeResolver(), vista.puedeCerrar(),
            vista.puedeReabrir(), vista.puedeCancelar(), vista.puedeComentar(), vista.puedeAprobar(),
            vista.puedeRechazar(), vista.puedeReasignar()
        };
        int[] posiciones = new int[ETIQUETAS_ACCION.length];
        int cantidad = 0;
        for (int i = 0; i < ETIQUETAS_ACCION.length; i++) {
            if (permitidas[i]) {
                posiciones[cantidad] = i;
                cantidad++;
                System.out.println(cantidad + ". " + ETIQUETAS_ACCION[i]);
            }
        }
        System.out.println("0. Volver");
        int eleccion = numero(cantidad);
        if (eleccion <= 0) {
            return;
        }
        ejecutarAccion(posiciones[eleccion - 1], codigo);
    }

    private void ejecutarAccion(int accion, String codigo) throws IOException {
        switch (accion) {
            case 0 -> mostrar(control.ponerEnEspera(codigo, pedir("Motivo de la espera: ")));
            case 1 -> mostrar(control.reanudar(codigo));
            case 2 -> mostrar(control.resolver(codigo, pedir("Solución aplicada: ")));
            case 3 -> mostrar(control.cerrar(codigo));
            case 4 -> mostrar(control.reabrir(codigo, pedir("Motivo de la reapertura: ")));
            case 5 -> mostrar(control.cancelar(codigo, pedir("Motivo de la cancelación: ")));
            case 6 -> mostrar(control.comentar(codigo, pedir("Comentario: ")));
            case 7 -> mostrar(control.aprobar(codigo));
            case 8 -> mostrar(control.rechazar(codigo, pedir("Motivo del rechazo: ")));
            case 9 -> reasignar(codigo);
            default -> { }
        }
    }

    private void reasignar(String codigo) throws IOException {
        Ticket ticket = control.getAlmacen().buscarTicket(codigo);
        if (ticket == null) {
            System.out.println("Ticket no encontrado.");
            return;
        }
        String tecnico = elegir("Técnico destino:", FabricaOpciones.tecnicosParaReasignar(control.getAlmacen(), ticket));
        if (tecnico != null) {
            mostrar(control.reasignar(codigo, tecnico));
        }
    }

    private void pedirYGestionar(String pregunta) throws IOException {
        String codigo = pedir(pregunta);
        if (!codigo.isEmpty()) {
            gestionarTicket(codigo);
        }
    }

    private void deshacerUltima() {
        if (!control.puedeDeshacer()) {
            System.out.println("No hay ninguna acción para deshacer.");
            return;
        }
        System.out.println("Se deshará: " + control.describirUltimaAccion());
        mostrar(control.deshacerUltimaAccion());
    }

    private String elegir(String titulo, ListaOpciones opciones) throws IOException {
        System.out.println(titulo);
        int[] posiciones = new int[opciones.getCantidad()];
        int cantidad = 0;
        for (int i = 0; i < opciones.getCantidad(); i++) {
            OpcionLista opcion = opciones.obtener(i);
            if (!opcion.esNinguna()) {
                posiciones[cantidad] = i;
                cantidad++;
                System.out.println("  " + cantidad + ". " + opcion.getEtiqueta());
            }
        }
        if (cantidad == 0) {
            System.out.println("  (no hay opciones disponibles)");
            return null;
        }
        System.out.print("Seleccione un número (0 para cancelar): ");
        int eleccion = numero(cantidad);
        if (eleccion <= 0) {
            return null;
        }
        return opciones.obtener(posiciones[eleccion - 1]).getId();
    }

    private int numero(int maximo) throws IOException {
        int valor;
        try {
            valor = Integer.parseInt(leer());
        } catch (NumberFormatException e) {
            valor = -1;
        }
        if (valor < 0 || valor > maximo) {
            System.out.println("Opción no válida.");
            return -1;
        }
        return valor;
    }

    private String pedir(String etiqueta) throws IOException {
        System.out.print(etiqueta);
        return leer();
    }

    private String leer() throws IOException {
        String linea = entrada.readLine();
        if (linea == null) {
            System.out.println();
            System.out.println("Entrada cerrada. Saliendo del sistema...");
            System.exit(0);
        }
        return linea.trim();
    }

    private static void mostrar(ResultadoOperacion<?> resultado) {
        System.out.println((resultado.isExito() ? "[OK] " : "[ERROR] ") + resultado.getMensaje());
    }

    private static void mostrarTabla(ResultadoOperacion<TablaDatos> resultado) {
        if (!resultado.isExito() || !resultado.tieneDato()) {
            mostrar(resultado);
            return;
        }
        TablaDatos tabla = resultado.getDato();
        if (tabla.estaVacia()) {
            System.out.println("No hay registros.");
            return;
        }
        StringBuilder cabecera = new StringBuilder();
        for (int c = 0; c < tabla.getCantidadColumnas(); c++) {
            cabecera.append(celda(tabla.getNombreColumna(c)));
        }
        System.out.println(cabecera.toString().stripTrailing());
        System.out.println("-".repeat(ANCHO_CELDA * tabla.getCantidadColumnas()));
        for (int f = 0; f < tabla.getCantidadFilas(); f++) {
            StringBuilder fila = new StringBuilder();
            for (int c = 0; c < tabla.getCantidadColumnas(); c++) {
                fila.append(celda(tabla.getValor(f, c)));
            }
            System.out.println(fila.toString().stripTrailing());
        }
        System.out.println(tabla.getCantidadFilas() + " registro(s).");
    }

    private static String celda(String texto) {
        String limpio = (texto == null) ? "" : texto;
        if (limpio.length() > ANCHO_CELDA - 2) {
            limpio = limpio.substring(0, ANCHO_CELDA - 5) + "...";
        }
        return String.format("%-" + ANCHO_CELDA + "s", limpio);
    }

    private static void encabezado(String titulo) {
        System.out.println();
        System.out.println("=".repeat(60));
        System.out.println(titulo);
        System.out.println("=".repeat(60));
    }
}
