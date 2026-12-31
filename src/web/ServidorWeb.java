package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import Servicios.*;
import Presentacion.TriageBloqueo;
import Persistencia.ArchivoSoporte;
import modelo.Auditoria.AccionAuditoria;
import modelo.Catalogo.*;
import modelo.Enums.*;
import modelo.Organizacion.*;
import modelo.Reportes.ReporteSoporte;
import modelo.Tickets.*;
import modelo.Tickets.Incidencia.TicketIncidencia;
import modelo.Tickets.Requerimiento.TicketRequerimiento;
import modelo.Users.*;
import Presentacion.Validadores;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Executors;

import javax.accessibility.AccessibilityProvider;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;

/**
 * Adaptador web sobre los servicios ORIGINALES del proyecto Eclipse.
 * JDK 17+ sin Spring ni dependencias externas; pensado solo para ejecución local de demostración.
 */
public final class ServidorWeb {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", new Locale("es", "EC"));
    private static final String COOKIE = "BANCO_ANDINO_SESSION";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, Sesion> SESIONES = new HashMap<>();
    private static GestorSoporteBancario gestor;
    private static final Path DATA_FILE = Path.of("data", "datos_sistema.dat");
    private static final Path WEB_DIR = Path.of("web", "assets").toAbsolutePath();

    private record Sesion(String usuarioId, String csrf) {}

    private static final long CADUCIDAD_MS = 30*60*1000L;
    private static final Map<String,Long> ACTIVIDAD = new HashMap<>();

    private static void validar(String... errores){
        for (String e : errores){
            if (Validadores.hayError(e)) throw new IllegalArgumentException(e);
        }
    }

    public static void main(String[] args) throws Exception {
        Files.createDirectories(DATA_FILE.getParent());
        boolean nuevo = !Files.exists(DATA_FILE);
        gestor = GestorSoporteBancario.abrir(DATA_FILE);
        if (nuevo) {
            DatosIniciales.agregarUsuariosDeEjemplo(gestor.getAlmacen());
            if (args.length < 2 || !"--limpio".equals(args[1])) {
                crearDatosDemostracion();
            }
            gestor.guardar();
        }
        //int puerto = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        //HttpServer servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), puerto), 0);
        int puertoInicial= args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        HttpServer servidor = null;
        int puerto = puertoInicial;
        for(int i = 0; i<20 && servidor == null; i++){
            puerto = puertoInicial  + i;
            try{
                servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(),puerto),0);

            }catch(BindException ex){
                System.out.println("Puerto" + puerto + " ocupado, probando el siguiente...");
            }
        }
        if(servidor==null) throw new IllegalStateException ("No hay puertos libres desde el "+puertoInicial);

        servidor.createContext("/", ServidorWeb::atender);
        // Procesamiento secuencial para respetar las estructuras mutables del proyecto académico.
        servidor.setExecutor(Executors.newSingleThreadExecutor());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { gestor.guardarSiHayCambios(); } catch (Exception ex) { System.err.println(ex.getMessage()); }
        }));
        servidor.start();

        try{
            if(!GraphicsEnvironment.isHeadless() && Desktop.isDesktopSupported())
                Desktop.getDesktop().browse(URI.create("http://localhost:" +puerto));
        }catch (Exception ex){}

        System.out.println("\nBANCO ANDINO | Soporte técnico web");
        System.out.println("Abre en tu navegador: http://localhost:" + puerto);
        System.out.println("Usuario administrador: admin / Admin2026");
        System.out.println("Técnico: cmora / Demo2026 | Solicitante: atorres / Demo2026");
        System.out.println("Para detenerlo: Ctrl+C\n");
    }


    /** Casos de ejemplo generados por los servicios Java originales.
     *  Se cargan SOLO cuando aún no existe archivo de datos y no se usa --limpio. */
    private static void crearDatosDemostracion() {
        String ana = gestor.getUsuarios().buscarPorUsuarioRed("atorres").getIdUsuario();
        String luis = gestor.getUsuarios().buscarPorUsuarioRed("lparedes").getIdUsuario();
        String rosa = gestor.getUsuarios().buscarPorUsuarioRed("rcabrera").getIdUsuario();
        var tickets = gestor.getTickets();
        tickets.crearIncidencia(ana, "P-SIS", "PC-MACH", 3,
            "Error de acceso al sistema bancario", "El sistema de caja rechaza el ingreso desde la estación principal.");
        tickets.crearIncidencia(ana, "P-IMP", "IMP-MACH", 1,
            "Impresora de cajas no imprime", "La impresora presenta fallas desde esta mañana.");
        tickets.crearIncidencia(luis, "P-RED", "SW-QUITO", 3,
            "Interrupción de red en la agencia", "Los equipos de la agencia no cuentan con conexión a la red interna.");
        tickets.crearIncidencia(rosa, "P-ATM", "ATM-PINAS", 3,
            "Cajero automático fuera de servicio", "El cajero no permite realizar transacciones a los clientes.");
        tickets.crearRequerimiento(ana, "S-MON", "Solicitud de nuevo monitor", "El monitor de ventanilla presenta fallas de imagen.");
        tickets.crearRequerimiento(rosa, "S-TON", "Reposición de tóner", "Solicitamos insumos de impresión para el área de créditos.");
        tickets.crearRequerimiento(luis, "S-USR", "Alta de cuenta para nuevo empleado", "Se requiere un usuario del sistema bancario para nuevo ingreso.");
        for (String nombre : new String[]{"cmora", "asalazar"}) {
            String id = gestor.getUsuarios().buscarPorUsuarioRed(nombre).getIdUsuario();
            try {
                Ticket atendido = tickets.atenderSiguiente(id);
                if (atendido != null && nombre.equals("cmora")) {
                    tickets.resolver(id, atendido.getCodigoTicket(), "Se verificó el equipo y se restableció el funcionamiento.");
                }
            } catch (IllegalStateException ex) {
                System.err.println("Datos demo: " + ex.getMessage());
            }
        }
    }

    private static void atender(HttpExchange x) throws IOException {
        try {
            String ruta = x.getRequestURI().getPath();
            if (ruta.startsWith("/assets/")) { archivoEstatico(x, ruta); return; }
            Map<String,String> q = parametros(x.getRequestURI().getRawQuery());
            Sesion ses = sesion(x);
            Usuario u = ses == null ? null : gestor.getUsuarios().buscarPorId(ses.usuarioId);
            boolean post = "POST".equalsIgnoreCase(x.getRequestMethod());
            if (post) {
                Map<String,String> p = formulario(x);
                if (ruta.equals("/login")) { iniciarSesion(x, p); return; }
                if (ruta.equals("/registro")) { registrar(x, p); return; }
                if (u == null) { redirigir(x, "/login?error=" + enc("Inicia sesión para continuar")); return; }
                if (ses == null || !ses.csrf.equals(p.get("csrf"))) { enviar(x, 403, "<h1>Solicitud no autorizada</h1>"); return; }
                actuar(x, ruta, u, p);
                return;
            }
            if (!"GET".equalsIgnoreCase(x.getRequestMethod())) { enviar(x, 405, "Método no permitido"); return; }
            if (ruta.equals("/") || ruta.equals("/index.html")) { redirigir(x, u == null ? "/login" : "/inicio"); return; }
            if (ruta.equals("/login")) { if (u != null) redirigir(x,"/inicio"); else enviar(x, 200, paginaAcceso(q)); return; }
            if (ruta.equals("/registro")) { enviar(x,200,paginaRegistro(q)); return; }
            if (u == null) { redirigir(x,"/login"); return; }
            String html = switch (ruta) {
                case "/inicio" -> tablero(u,ses,q);
                case "/tickets" -> paginaTickets(u,ses,q);
                case "/ticket" -> paginaDetalle(u,ses,q);
                case "/nuevo-ticket" -> paginaNuevo(u,ses,q);
                case "/tecnicos" -> paginaTecnicos(u,ses,q);
                case "/usuarios" -> paginaUsuarios(u,ses,q);
                case "/reportes" -> paginaReportes(u,ses,q);
                case "/organizacion" -> paginaOrganizacion(u,ses,q);
                case "/infraestructura" -> paginaInfra(u,ses,q);
                case "/sla" -> paginaSla(u,ses,q);
                case "/perfil" -> paginaPerfil(u,ses,q);
                case "/respaldo" -> { if (!esAdmin(u)) throw new SecurityException("Acceso restringido"); backup(x); yield null; }
                default -> errorPagina(u,ses,"Página no encontrada", "Esta ruta no existe.","/inicio",q);
            };
            if (html != null) enviar(x,200,html);
        } catch (SecurityException e) {
            enviar(x, 403, "<!doctype html><html lang='es'><meta charset='utf-8'><title>Acceso denegado</title><body style='font:16px system-ui;padding:55px'><h2>Acceso denegado</h2><p>" + h(e.getMessage()) + "</p><a href='/inicio'>Volver al panel</a></body></html>");
        
        }catch (IllegalArgumentException e){
            enviar(x, 400,"<!doctype html><html lang='es'><meta charset='utf-8'><title>Solicitud no válida</title>"
            + "<body style='font:16px system-ui;padding:55px'><h2>Solicitud no válida</h2>"
            + "<p>Revisa los datos enviados e inténtalo de nuevo.</p><a href='/'>Volver</a></body></html>");
        
        } catch (Exception e) {
            System.err.println("Error en petición " + x.getRequestURI() + ": " + e);
            enviar(x, 500, "<!doctype html><html lang='es'><meta charset='utf-8'><title>Error</title><body style='font:16px system-ui;padding:55px'><h2>No se pudo completar la operación</h2><p>" + "Ocurrio un Error Interno, Intentalo de nuevo" + "</p><a href='/inicio'>Volver</a></body></html>");
        
        } finally { x.close(); }
    }

    private static void archivoEstatico(HttpExchange x, String ruta) throws IOException {
        if (!ruta.equals("/assets/estilos.css") && !ruta.equals("/assets/app.js")) { enviar(x,404,"No encontrado"); return; }
        Path path = WEB_DIR.resolve(ruta.substring("/assets/".length()));
        if (!Files.isRegularFile(path)) { enviar(x,404,"Archivo no encontrado"); return; }
        byte[] bytes = Files.readAllBytes(path);
        x.getResponseHeaders().add("Content-Type",ruta.endsWith(".css") ? "text/css; charset=UTF-8" : "text/javascript; charset=UTF-8");
        x.getResponseHeaders().add("Cache-Control","no-cache");
        x.sendResponseHeaders(200,bytes.length);
        try (OutputStream os=x.getResponseBody()) { os.write(bytes); }
    }

    /** Plantilla HTML real, editable desde web/plantillas/acceso.html. */
    private static String paginaAcceso(Map<String,String> q) {
        return plantilla("acceso.html").replace("{{AVISO}}", aviso(q));
    }

    /** Registro HTML editable y departamentos cargados desde el organigrama Java. */
    private static String paginaRegistro(Map<String,String> q) {
        StringBuilder opciones = new StringBuilder();
        for (UnidadOrganizativa zona : gestor.getAlmacen().getOrganigrama().listarHijos(DatosIniciales.ID_BANCO)) {
            for (UnidadOrganizativa agencia : gestor.getAlmacen().getOrganigrama().listarHijos(zona.getId())) {
                for (UnidadOrganizativa dep : gestor.getAlmacen().getOrganigrama().listarHijos(agencia.getId())) {
                    opciones.append("<option value='").append(h(dep.getId())).append("'>")
                        .append(h(agencia.getNombre() + " · " + dep.getNombre())).append("</option>");
                }
            }
        }
        return plantilla("registro.html").replace("{{DEPARTAMENTOS}}", opciones.toString())
                .replace("{{AVISO}}", aviso(q));
    }

    private static void iniciarSesion(HttpExchange x, Map<String,String> p) throws IOException {
        ResultadoInicioSesion resultado = gestor.getUsuarios().iniciarSesion(valor(p,"usuario"),valor(p,"clave"));
        gestor.guardarSiHayCambios();
        if (!resultado.esCorrecto()) { redirigir(x,"/login?error="+enc(resultado.getMensaje())); return; }
        byte[] salt=new byte[32]; RANDOM.nextBytes(salt);
        String id=Base64.getUrlEncoder().withoutPadding().encodeToString(salt);
        byte[] rand=new byte[24]; RANDOM.nextBytes(rand);
        ACTIVIDAD.put(id,System.currentTimeMillis());
        SESIONES.put(id,new Sesion(resultado.getUsuario().getIdUsuario(),Base64.getUrlEncoder().withoutPadding().encodeToString(rand)));
        x.getResponseHeaders().add("Set-Cookie",COOKIE+"="+id+"; HttpOnly; SameSite=Lax; Path=/");
        redirigir(x,"/inicio?ok="+enc("¡Bienvenido al sistema!"));
    }

    private static void registrar(HttpExchange x, Map<String,String> p) throws IOException {
        try {
            validar(
                Validadores.validarNombre(valor(p, "nombre"),"El nombre"),
                Validadores.validarNombre(valor(p, "apellido"),"El apellido"),
                Validadores.validarCedula(valor(p, "cedula")),
                Validadores.validarUsuarioRed(valor(p, "usuario")),
                Validadores.validarContrasena(valor(p, "clave")),
                Validadores.validarConfirmacion(valor(p,"clave"),valor(p,"confirmar")),
                Validadores.validarSeleccion(valor(p,"departamento"), "el departamento"));
            
            
            gestor.getUsuarios().registrarSolicitante(valor(p,"nombre"),valor(p,"apellido"),valor(p,"cedula"),valor(p,"usuario"),valor(p,"clave"),valor(p,"departamento"));
            gestor.guardar();
            redirigir(x,"/login?ok="+enc("Cuenta creada. Ya puedes iniciar sesión."));
        } catch (Exception ex) { redirigir(x,"/registro?error="+enc(ex.getMessage())); }
    }

    private static void actuar(HttpExchange x, String ruta, Usuario u, Map<String,String> p) throws IOException {
        String destino="/inicio", mensaje="Acción completada correctamente";
        try {
            switch(ruta) {
                case "/logout": {
                    String cookie=obtenerCookie(x);
                    SESIONES.remove(cookie);
                    x.getResponseHeaders().add("Set-Cookie",COOKIE+"=; HttpOnly; SameSite=Lax; Path=/; Max-Age=0");
                    redirigir(x,"/login?ok="+enc("Sesión cerrada")); return;
                }
                case "/tickets/nuevo": {
                    exigirSolicitante(u);
                    String tipo=valor(p,"tipo_ticket");
                    Ticket t;
                    validar(Validadores.validarTitulo(valor(p,"titulo")),
                            Validadores.validarDescripcion(valor(p,"descripcion")));
                    if (tipo.equals("incidencia")) {
                        String c=valor(p,"clientes"), e=valor(p,"empleado");
                        if (!c.equals("si") && !c.equals("no")) throw new IllegalArgumentException("Responde la primera pregunta del diagnóstico");
                        if (c.equals("no") && !e.equals("si") && !e.equals("no")) throw new IllegalArgumentException("Responde la segunda pregunta del diagnóstico");
                        var equipoElegido = gestor.getAlmacen().getInfraestructura().obtenerEquipo(valor(p,"equipo"));
                        var agenciaUsuario = gestor.getAlmacen().getOrganigrama().obtenerAgencia(((Solicitante)u).getDepartamento().getId());
                        if(equipoElegido !=null && agenciaUsuario !=null && !equipoElegido.getIdAgencia().equals(agenciaUsuario.getId()))
                            throw new IllegalArgumentException("Ese equipo no pertenece a tu agencia");                        
                        int bloqueo=c.equals("si")?3:e.equals("si")?2:1;
                        t=gestor.getTickets().crearIncidencia(u.getIdUsuario(),valor(p,"tipo_problema"),valor(p,"equipo"),bloqueo,valor(p,"titulo"),valor(p,"descripcion"));
                    } else if (tipo.equals("requerimiento")) {
                        t=gestor.getTickets().crearRequerimiento(u.getIdUsuario(),valor(p,"tipo_servicio"),valor(p,"titulo"),valor(p,"descripcion"));
                    } else throw new IllegalArgumentException("Selecciona un tipo de ticket");
                    destino="/ticket?codigo="+enc(t.getCodigoTicket());
                    mensaje="Ticket "+t.getCodigoTicket()+" registrado y evaluado correctamente";
                    break;
                }
                case "/ticket/accion": {
                    String codigo=valor(p,"codigo"), a=valor(p,"accion");
                    Ticket t=gestor.getTickets().buscarPorCodigo(codigo);
                    if (t==null || !visible(u,t)) throw new SecurityException("No tienes acceso a ese ticket");
                    destino="/ticket?codigo="+enc(codigo);
                    switch(a) {
                        case "comentar" -> gestor.getTickets().agregarComentario(codigo,u.getIdUsuario(),valor(p,"texto"));
                        case "cerrar" -> gestor.getTickets().cerrar(codigo,u.getIdUsuario());
                        case "reabrir" -> gestor.getTickets().reabrir(codigo,u.getIdUsuario(),valor(p,"texto"));
                        case "cancelar" -> gestor.getTickets().cancelar(codigo,u.getIdUsuario(),valor(p,"texto"));
                        case "resolver" -> { exigirTecnico(u); gestor.getTickets().resolver(u.getIdUsuario(),codigo,valor(p,"texto")); }
                        case "espera" -> { exigirTecnico(u); gestor.getTickets().ponerEnEspera(u.getIdUsuario(),codigo,valor(p,"texto")); }
                        case "reanudar" -> { exigirTecnico(u); gestor.getTickets().reanudar(u.getIdUsuario(),codigo); }
                        case "aprobar" -> gestor.getTickets().aprobarRequerimiento(codigo,u.getIdUsuario());
                        case "rechazar" -> gestor.getTickets().rechazarRequerimiento(codigo,u.getIdUsuario(),valor(p,"texto"));
                        case "reasignar" -> { exigirAdmin(u); gestor.getTickets().reasignar(codigo,valor(p,"tecnico"),u.getIdUsuario()); }
                        default -> throw new IllegalArgumentException("Acción desconocida");
                    }
                    break;
                }
                case "/tecnicos/siguiente": {
                    exigirTecnico(u);
                    Ticket t=gestor.getTickets().atenderSiguiente(u.getIdUsuario());
                    if(t != null) {destino="/ticket?codigo="+enc(t.getCodigoTicket()); mensaje="Atención iniciada";}
                    else {destino="/tecnicos"; mensaje="No tienes tickets pendientes por atender";}
                    break;
                }
                case "/tecnicos/crear": {
                    exigirAdmin(u);
                    validar(
                            Validadores.validarNombre(valor(p, "nombre"),"El nombre"),
                            Validadores.validarNombre(valor(p, "apellido"),"El apellido"),
                            Validadores.validarCedula(valor(p, "cedula")),
                            Validadores.validarUsuarioRed(valor(p, "usuario")),
                            Validadores.validarContrasena(valor(p, "clave")));
                    Especialidad esp;
                    try {esp = Especialidad.valueOf(valor(p,"especialidad"));}
                    catch(IllegalArgumentException ex){throw new IllegalArgumentException("Selecciona una especialidad valida");}
                    gestor.getUsuarios().registrarTecnico(u.getIdUsuario(),valor(p,"nombre"),valor(p,"apellido"),valor(p,"cedula"),valor(p,"usuario"),valor(p,"clave"),esp,valor(p,"agencia"));
                    destino="/tecnicos"; mensaje="Técnico registrado correctamente";
                    break;
                }
                case "/tecnicos/estado": {
                    exigirAdmin(u); destino="/tecnicos";
                    if (valor(p,"activo").equals("si")) {gestor.getUsuarios().activarTecnico(u.getIdUsuario(),valor(p,"id"));mensaje="Técnico activado";}
                    else {gestor.getUsuarios().desactivarTecnico(u.getIdUsuario(),valor(p,"id"));mensaje="Técnico desactivado; se revisó su carga";}
                    break;
                }
                case "/usuarios/desbloquear": {
                    exigirAdmin(u); gestor.getUsuarios().desbloquear(u.getIdUsuario(),valor(p,"id")); destino="/usuarios"; mensaje="Cuenta desbloqueada";break;
                }
                case "/sla/revisar": {
                    exigirAdmin(u);
                    int cuantos=gestor.getSla().revisarYEscalar().getTamanio();
                    destino="/sla"; mensaje="Revisión completada: "+cuantos+" escalamiento(s) registrado(s)";break;
                }
                case "/perfil/clave": {
                    if(!valor(p,"nueva").equals(valor(p,"confirmar"))) throw new IllegalArgumentException("La confirmación no coincide");
                    if(!gestor.getUsuarios().cambiarContrasena(u.getIdUsuario(),valor(p,"actual"),valor(p,"nueva"))) throw new IllegalArgumentException("La contraseña actual no es correcta");
                    destino="/perfil"; mensaje="Contraseña actualizada";break;
                }
                default: throw new IllegalArgumentException("Ruta no disponible: "+ruta);
            }
            gestor.guardar();
            redirigir(x,destino+(destino.contains("?")?"&":"?")+"ok="+enc(mensaje));
        } catch (Exception ex) {
            System.err.println("Acción "+ruta+": "+ex.getMessage());
            if(ruta.startsWith("/ticket/")) destino="/ticket?codigo="+enc(valor(p,"codigo"));
            else if(ruta.startsWith("/tecnicos/")) destino="/tecnicos";
            else if(ruta.startsWith("/usuarios/")) destino="/usuarios";
            else if(ruta.startsWith("/sla/")) destino="/sla";
            else if(ruta.startsWith("/perfil/")) destino="/perfil";
            else if(ruta.startsWith("/tickets/")) destino="/nuevo-ticket";
            redirigir(x,destino+(destino.contains("?")?"&":"?")+"error="+enc(ex.getMessage()==null?"Error desconocido":ex.getMessage()));
        }
    }

    private static String tablero(Usuario u, Sesion s, Map<String,String> q) {
        List<Ticket> todos=ticketsVisibles(u);
        int activos=0,resueltos=0,criticos=0;
        for(Ticket t:todos) {if(t.getEstado().esActivo()) activos++; if(t.fueResuelto()) resueltos++;if(t.getNivelPrioridad()==NivelPrioridad.CRITICA) criticos++;}
        String nombre=u.getNombre();
        String cta=u instanceof Solicitante ? "<a class='btn btn-light' href='/nuevo-ticket'>+ Crear nuevo ticket →</a>" : "<a class='btn btn-light' href='/tickets'>Ver tickets →</a>";
        StringBuilder b=new StringBuilder();
        b.append("<div class='eyebrow'>CENTRO DE OPERACIONES / VISIÓN GENERAL</div><div class='page-heading'><div><h1>Panel principal</h1><p>Control de operaciones y solicitudes del soporte tecnológico.</p></div><span class='date-tag'>◷ ").append(h(LocalDate.now().format(DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy",new Locale("es","EC"))))).append("</span></div>");
        b.append(aviso(q)).append("<section class='hero'><div class='hero-copy'><span class='hero-tag'>SISTEMA EN LÍNEA <i></i></span><h2>¡Bienvenido, ").append(h(nombre)).append("!</h2><p>Administra incidencias, requerimientos y seguimiento SLA desde un solo lugar. Tu panel está preparado para tu rol de ").append(h(u.getRol().getEtiqueta().toLowerCase())).append(".</p></div>").append(cta).append("<span class='hero-ring one'></span><span class='hero-ring two'></span></section>");
        b.append("<section class='metric-grid'>");
        b.append(metrica("Tickets visibles",todos.size(),"◫","blue","Solicitudes en tu panel"));
        b.append(metrica("En seguimiento",activos,"◷","amber","Tickets activos"));
        b.append(metrica("Resueltos",resueltos,"✓","green","Con solución registrada"));
        b.append(metrica("Prioridad crítica",criticos,"⚑","red","Incidencias prioritarias"));
        b.append("</section><div class='section-title'><div><h2>Accesos rápidos</h2><p>Lo más importante, a un clic de distancia.</p></div></div><section class='quick-grid'>");
        if (u instanceof Solicitante) b.append(atajo("Nuevo ticket","Reporta un incidente o solicitud","/nuevo-ticket","＋","mint"));
        b.append(atajo("Gestionar tickets","Consulta estado y seguimiento","/tickets","▤","blue"));
        if(esAdmin(u)) b.append(atajo("Equipo técnico","Especialidades y asignaciones","/tecnicos","♙","amber"));
        else if(u instanceof Asignatario) b.append(atajo("Mi cola de trabajo","Atiende el siguiente ticket","/tecnicos","♙","amber"));
        b.append(atajo("Monitoreo SLA","Vencimientos y escalamiento","/sla","◷","red"));
        b.append(atajo("Reportes","Analiza el desempeño","/reportes","▥","green"));
        b.append("</section><section class='panel'><div class='panel-heading'><div><h2>Actividad reciente</h2><p>Tickets ordenados por código mediante el índice AVL original.</p></div><a href='/tickets' class='text-link'>Ver todos →</a></div>");
        b.append(tablaTickets(todos,6)).append("</section>");
        return marco(u,s,"Panel principal","/inicio",b.toString());
    }

    private static String paginaTickets(Usuario u,Sesion s,Map<String,String> q) {
        List<Ticket> ts=ticketsVisibles(u);
        String desde=q.getOrDefault("desde", "").trim(), hasta=q.getOrDefault("hasta", "").trim();
        if (!desde.isBlank() && !hasta.isBlank()) {
            List<Ticket> rango=new ArrayList<>();
            try {
                for (Ticket t:gestor.getTickets().buscarPorRango(desde, hasta)) {
                    if (visible(u,t)) rango.add(t);
                }
                ts=rango;
            } catch (IllegalArgumentException err) {
                q=new HashMap<>(q);
                q.put("error", err.getMessage());
            }
        }
        StringBuilder b=new StringBuilder();
        b.append(encabezado("Gestión de tickets","Busca solicitudes, consulta su detalle y realiza el seguimiento de cada caso."));
        b.append(aviso(q)).append("<section class='panel'><div class='panel-heading'><div><h2>Registro de solicitudes</h2><p>").append(ts.size()).append(" tickets disponibles para tu rol</p></div>");
        if(u instanceof Solicitante)b.append("<a href='/nuevo-ticket' class='btn btn-primary'>+ Nuevo ticket</a>");
        b.append("</div><div class='filters'><input id='ticketSearch' type='search' placeholder='⌕  Buscar por código, asunto o solicitante…' aria-label='Buscar tickets'><select id='ticketStatus'><option value=''>Todos los estados</option>");
        for(EstadoTicket estado:EstadoTicket.values())b.append("<option value='").append(h(estado.getEtiqueta())).append("'>").append(h(estado.getEtiqueta())).append("</option>");
        b.append("</select><select id='ticketType'><option value=''>Todos los tipos</option><option>Incidencia</option><option>Requerimiento</option></select></div>");
        b.append("<form class='range-form' method='get' action='/tickets'><span>Índice AVL · rango de códigos</span><input name='desde' value='")
         .append(h(desde)).append("' placeholder='Desde: TCK-001' aria-label='Código desde'><input name='hasta' value='")
         .append(h(hasta)).append("' placeholder='Hasta: TCK-020' aria-label='Código hasta'><button class='btn btn-outline btn-sm'>Consultar rango</button><a href='/tickets' class='range-reset'>Limpiar</a></form>");
        b.append(tablaTickets(ts,0)).append("</section>");
        return marco(u,s,"Tickets","/tickets",b.toString());
    }

    private static String paginaDetalle(Usuario u,Sesion s,Map<String,String> q) {
        Ticket t=gestor.getTickets().buscarPorCodigo(q.getOrDefault("codigo",""));
        if(t==null) return errorPagina(u,s,"Ticket no encontrado","No existe un ticket con ese código.","/tickets",q);
        if(!visible(u,t)) throw new SecurityException("No puedes consultar tickets ajenos");
        StringBuilder b=new StringBuilder();
        b.append("<div class='bread'><a href='/tickets'>← Volver a tickets</a><span>/</span><strong>").append(h(t.getCodigoTicket())).append("</strong></div>");
        b.append("<div class='detail-head'><div><span class='eyebrow'>SEGUIMIENTO DE SOLICITUD</span><h1>").append(h(t.getTitulo())).append("</h1><p><b>").append(h(t.getCodigoTicket())).append("</b> · Creado ").append(fecha(t.getFechaCreacion())).append(" · ").append(h(t.getTipoTicket())).append("</p></div><div class='detail-badges'>").append(pillEstado(t.getEstado())).append(pillPrioridad(t.getNivelPrioridad())).append("</div></div>").append(aviso(q));
        b.append("<div class='detail-grid'><div class='col-stack'><section class='panel'><div class='panel-heading'><div><h2>Información del ticket</h2><p>Datos del caso registrado en el sistema Java.</p></div></div><div class='facts-grid'>");
        b.append(fact("Categoría / servicio",t.getNombreTipo())).append(fact("Solicitante",t.getSolicitante().getNombreCompleto()));
        b.append(fact("Técnico responsable",t.getAsignatario()==null?"En cola global":t.getAsignatario().getNombreCompleto()));
        b.append(fact("Prioridad calculada",t.getNivelPrioridad().getEtiqueta()+" · "+t.getPuntajePrioridad()+" puntos"));
        b.append(fact("Fecha límite SLA",fecha(t.getFechaLimiteResolucion())));
        b.append(fact("Escalamiento",String.valueOf(t.getNivelEscalamiento())+" / 3"));
        b.append("</div><div class='description'><span class='label-small'>DESCRIPCIÓN</span><p>").append(h(t.getDescripcion())).append("</p></div>");
        if(t.getSolucion()!=null && !t.getSolucion().isBlank()) b.append("<div class='solution'><strong>✓ Solución aplicada</strong><p>").append(h(t.getSolucion())).append("</p></div>");
        b.append("</section>");
        if(t instanceof TicketIncidencia inc) {
            FactoresPrioridad f=inc.getFactores();
            b.append("<section class='panel'><div class='panel-heading'><div><h2>Priorización inteligente</h2><p>Cuatro factores calculados en Java (rango 4–12).</p></div><span class='score-circle'>").append(t.getPuntajePrioridad()).append("<small>/ 12</small></span></div>");
            b.append("<div class='factor-grid'>").append(factor("Alcance por grafo",f.getAlcance())).append(factor("Bloqueo / triage",f.getBloqueo())).append(factor("Criticidad del área",f.getCriticidadDepartamento())).append(factor("Complejidad",f.getComplejidad())).append("</div>");
            ImpactoFalla imp=gestor.getAlmacen().getInfraestructura().analizarFalla(inc.getEquipoAfectado().getId());
            b.append("<div class='info-note'>◉ <b>Impacto de infraestructura (BFS/DFS):</b> ").append(h(inc.getEquipoAfectado().getNombre())).append(" — ").append(h(imp.getDescripcion())).append(".</div></section>");
        } else if(t instanceof TicketRequerimiento req){
            b.append("<section class='panel'><div class='panel-heading'><h2>Control de aprobación</h2></div><div class='info-note'>Estado: <strong>").append(h(req.getEstadoAprobacion())).append("</strong></div></section>");
        }
        b.append("<section class='panel'><div class='panel-heading'><div><h2>Comentarios e historial</h2><p>Registro de actividad del ticket.</p></div></div><div class='timeline'>");
        int cont=0;
        for(AccionAuditoria a:gestor.getAlmacen().listarAuditoriaDeTicket(t.getCodigoTicket())) {
            b.append("<div class='timeline-item'><div class='timeline-point'></div><div><strong>").append(h(a.getTipo().getEtiqueta())).append("</strong><p>").append(h(a.getDetalle())).append("</p><small>").append(fecha(a.getFecha())).append("</small></div></div>");cont++;
        }
        if(cont==0)b.append("<div class='empty-state'>Sin eventos registrados.</div>");
        b.append("</div><h3 class='subheading'>Conversación</h3>");
        int n=0;
        for(Comentario cm:t.getComentarios()) {
            b.append("<div class='comment'><span class='comment-avatar'>").append(iniciales(cm.getNombreAutor())).append("</span><div><div class='comment-header'><b>").append(h(cm.getNombreAutor())).append("</b><small>").append(fecha(cm.getFechaCreacion())).append("</small></div><p>").append(h(cm.getTexto())).append("</p></div></div>");n++;
        }
        if(n==0)b.append("<p class='muted'>Todavía no hay comentarios.</p>");
        if(!t.getEstado().esFinal()) {
            b.append("<form method='post' action='/ticket/accion' class='comment-form'>").append(ocultos(s,t,"comentar"));
            b.append("<textarea name='texto' required placeholder='Escribe una actualización o comentario…' rows='3'></textarea><button class='btn btn-primary'>Publicar comentario →</button></form>");
        }
        b.append("</section></div><aside class='col-stack'><section class='panel side-panel'><h2>Estado de atención</h2><div class='sla-card ").append(t.estaVencido(LocalDateTime.now())?"overdue":"").append("'><span class='overline'>PLAZO DE RESOLUCIÓN</span><strong>").append(fecha(t.getFechaLimiteResolucion())).append("</strong><small>")
          .append(t.getEstado().esActivo() ? (t.estaVencido(LocalDateTime.now())?"◉ SLA vencido":"◉ En seguimiento") : "◉ Solicitud finalizada").append("</small></div>");
        b.append("<div class='short-fact'><span>Solicitante</span><strong>").append(h(t.getSolicitante().getNombreCompleto())).append("</strong></div><div class='short-fact'><span>Asignación automática</span><strong>").append(h(t.getAsignatario()==null?"En cola":t.getAsignatario().getNombreCompleto())).append("</strong></div>");
        b.append("</section>");
        accionesDetalle(b,u,s,t);
        if(esAdmin(u) && t.getEstado().esActivo()) {
            b.append("<section class='panel side-panel'><h2>Evaluación de asignación</h2><p class='muted'>Candidatos calculados por Dijkstra, carga y especialidad.</p>");
            int candid=0;
            for(ServicioAsignacion.Candidato candidato:gestor.getAsignacion().evaluarCandidatos(t)) {
                b.append("<div class='short-fact'><span>").append(h(candidato.getTecnico().getNombreCompleto()))
                 .append(" · ").append(h(candidato.getTecnico().getEspecialidad().getEtiqueta()))
                 .append("</span><strong>Costo ponderado: ").append(candidato.getCosto())
                 .append(" · Traslado: ").append(candidato.getMinutosTraslado()).append(" min</strong></div>");
                candid++;
                if(candid>=4) break;
            }
            if(candid==0)b.append("<p class='muted'>Sin candidatos disponibles por el momento.</p>");
            b.append("</section>");
        }
        b.append("</aside></div>");
        return marco(u,s,"Ticket "+t.getCodigoTicket(),"/tickets",b.toString());
    }

    private static void accionesDetalle(StringBuilder b,Usuario u,Sesion s,Ticket t) {
        boolean admin=esAdmin(u), duenio=t.getSolicitante().getIdUsuario().equals(u.getIdUsuario());
        boolean tecnico=u instanceof Asignatario && t.getAsignatario()!=null && t.getAsignatario().getIdUsuario().equals(u.getIdUsuario());
        b.append("<section class='panel side-panel'><h2>Acciones disponibles</h2><p class='muted mb-14'>Solo se habilitan las operaciones permitidas para tu rol.</p>");
        if((duenio||admin)&&t.getEstado()==EstadoTicket.RESUELTO){
            b.append(botonAccion(s,t,"cerrar","✓ Cerrar ticket","btn-primary"));
            b.append(formAccion(s,t,"reabrir","Reabrir ticket","Motivo de reapertura","btn-outline"));
        }
        if((duenio||admin)&&t.getEstado().esActivo()&&t.getEstado()!=EstadoTicket.EN_PROGRESO)
            b.append(formAccion(s,t,"cancelar","Cancelar solicitud","Motivo de cancelación","btn-danger-outline"));
        if(tecnico) {
            if(t.getEstado()==EstadoTicket.EN_PROGRESO){
                b.append(formAccion(s,t,"resolver","Marcar como resuelto","Describe la solución aplicada","btn-primary"));
                b.append(formAccion(s,t,"espera","Poner en espera","Motivo de espera","btn-outline"));
            } else if(t.getEstado()==EstadoTicket.EN_ESPERA_USUARIO) {
                b.append(botonAccion(s,t,"reanudar","Reanudar atención","btn-primary"));
            }
        }
        if(t instanceof TicketRequerimiento req&&req.requiereAprobacionPendiente()&&(admin||tecnico)) {
            b.append(botonAccion(s,t,"aprobar","✓ Aprobar requerimiento","btn-primary"));
            b.append(formAccion(s,t,"rechazar","Rechazar requerimiento","Motivo de rechazo","btn-danger-outline"));
        }
        if(admin && t.getEstado().esActivo()) {
            b.append("<div class='divider-soft'></div><h3 class='subheading'>Reasignar técnico</h3><form method='post' action='/ticket/accion'>").append(ocultos(s,t,"reasignar"));
            b.append("<select name='tecnico' required><option value=''>Seleccionar técnico</option>");
            for(Asignatario tec:gestor.getUsuarios().listarTecnicos()) if(tec.isActivo())b.append("<option value='").append(h(tec.getIdUsuario())).append("'>").append(h(tec.getNombreCompleto())).append(" · ").append(h(tec.getEspecialidad().getEtiqueta())).append("</option>");
            b.append("</select><button class='btn btn-outline btn-full'>Reasignar →</button></form>");
        }
        if(!admin&&!duenio&&!tecnico)b.append("<p class='muted'>No hay acciones disponibles.</p>");
        b.append("</section>");
    }

    private static String botonAccion(Sesion s,Ticket t,String accion,String texto,String estilo) {
        return "<form method='post' action='/ticket/accion' class='action-form'>"+ocultos(s,t,accion)+"<button class='btn "+estilo+" btn-full' type='submit'>"+h(texto)+"</button></form>";
    }
    private static String formAccion(Sesion s,Ticket t,String accion,String texto,String placeholder,String estilo) {
        return "<form method='post' action='/ticket/accion' class='action-form'>"+ocultos(s,t,accion)+"<textarea name='texto' rows='2' placeholder='"+h(placeholder)+"' aria-label='"+h(placeholder)+"' required></textarea><button class='btn "+estilo+" btn-full' type='submit'>"+h(texto)+"</button></form>";
    }
    private static String ocultos(Sesion s,Ticket t,String accion){return csrf(s)+"<input type='hidden' name='codigo' value='"+h(t.getCodigoTicket())+"'><input type='hidden' name='accion' value='"+h(accion)+"'>";}

    private static String paginaNuevo(Usuario u,Sesion s,Map<String,String> q) {
        exigirSolicitante(u);
        Solicitante sol=(Solicitante)u;
        Catalogo cat=gestor.getAlmacen().getCatalogo();
        StringBuilder b=new StringBuilder(encabezado("Crear nuevo ticket","Registra una incidencia o solicita un servicio. La prioridad y la asignación se calculan en Java."));
        b.append(aviso(q));
        b.append("<div class='creation-grid'><section class='panel'><div class='steps'><span class='step active'>01 · Tipo de solicitud</span><span class='step'>02 · Contexto</span><span class='step'>03 · Enviar</span></div>");
        b.append("<form method='post' action='/tickets/nuevo' id='createTicketForm' class='form-stack'>").append(csrf(s));
        b.append("<div class='choice-row'><label class='choice-card'><input type='radio' name='tipo_ticket' value='incidencia' checked><span class='choice-icon mint'>⚡</span><b>Incidencia</b><small>Falla, interrupción o problema técnico</small></label><label class='choice-card'><input type='radio' name='tipo_ticket' value='requerimiento'><span class='choice-icon blue'>▧</span><b>Requerimiento</b><small>Pedido de software, equipos o accesos</small></label></div>");
        b.append("<div class='fields-head'>Información general</div><div class='form-grid'><label class='full'>Asunto del ticket<input name='titulo' maxlength='120' required placeholder='Ej. No puedo acceder al sistema bancario'></label><label class='full'>Descripción detallada<textarea name='descripcion' rows='4' required placeholder='Describe lo que ocurrió, desde cuándo y cómo afecta el trabajo…'></textarea></label></div>");
        b.append("<div id='incidenciaFields'><div class='fields-head'>Clasificación jerárquica del problema</div><div class='form-grid'>");
        b.append("<label>Categoría<select id='categoriaInc' required><option value=''>Selecciona categoría</option>");
        for(ElementoCatalogo e:cat.listarHijos(Catalogo.ID_RAIZ)) if(!e.getId().equals("G-SERV"))b.append("<option value='").append(h(e.getId())).append("'>").append(h(e.getNombre())).append("</option>");
        b.append("</select></label><label>Subcategoría<select id='subcatInc' required><option value=''>Elige categoría primero</option></select></label>");
        b.append("<label class='full'>Tipo de problema<select id='tipoInc' name='tipo_problema' required><option value=''>Selecciona el problema</option>");
        for(ElementoCatalogo cat0:cat.listarHijos(Catalogo.ID_RAIZ)) if(!cat0.getId().equals("G-SERV")) {
            for(ElementoCatalogo hijo:cat.listarHijos(cat0.getId())) {
                if(hijo instanceof TipoProblema tp) optionProblema(b,tp,cat0.getId(),"directo");
                else for(ElementoCatalogo subhijo:cat.listarHijos(hijo.getId()))
                    if(subhijo instanceof TipoProblema tp) optionProblema(b,tp,cat0.getId(),hijo.getId());
            }
        }
        b.append("</select></label><label class='full'>Equipo afectado<select name='equipo' id='equipoSelect' required><option value=''>Selecciona el dispositivo</option>");
        for(UnidadOrganizativa agencia:gestor.getAlmacen().getOrganigrama().listarPorTipo(TipoUnidad.AGENCIA)) {
            b.append("<optgroup label='").append(h(agencia.getNombre())).append("'>");
            for(Equipo eq:gestor.getAlmacen().getInfraestructura().listarEquiposDeAgencia(agencia.getId())) b.append("<option value='").append(h(eq.getId())).append("'>").append(h(eq.getNombre())).append("</option>");
            b.append("</optgroup>");
        }
        b.append("</select></label></div><div class='fields-head'>Diagnóstico guiado · Árbol de decisión</div>");
        b.append("<div class='triage-box'><p class='muted'>Responde sí o no. El sistema determina el bloqueo sin que tengas que asignar la prioridad manualmente.</p><fieldset><legend>¿La falla impide atender a los clientes?</legend><label><input type='radio' name='clientes' value='si' required> Sí</label><label><input type='radio' name='clientes' value='no'> No</label></fieldset><fieldset id='empleadoQuestion'><legend>¿La falla impide trabajar al empleado afectado?</legend><label><input type='radio' name='empleado' value='si'> Sí</label><label><input type='radio' name='empleado' value='no'> No</label></fieldset><div class='triage-result' id='triageResult'>◉ Responde para conocer el nivel de bloqueo.</div></div></div>");
        b.append("<div id='requerimientoFields' hidden><div class='fields-head'>Selecciona el servicio requerido</div><label>Tipo de requerimiento<select name='tipo_servicio' id='servicioSelect'><option value=''>Selecciona un servicio</option>");
        for(TipoServicio tp:cat.listarTiposServicio())b.append("<option value='").append(h(tp.getId())).append("'>").append(h(tp.getNombre())).append(tp.isRequiereAprobacion()?" · Requiere aprobación":"").append("</option>");
        b.append("</select></label><div class='info-note'>◉ Los requerimientos que necesitan aprobación serán revisados por el personal autorizado.</div></div>");
        b.append("<button type='submit' class='btn btn-primary btn-large'>Registrar ticket y calcular prioridad →</button></form></section>");
        b.append("<aside class='col-stack'><section class='panel side-panel'><div class='help-icon'>✧</div><h2>Un sistema inteligente</h2><p class='muted'>La lógica original del proyecto interviene al registrar una incidencia:</p><div class='info-list'><div><b>01</b><span>Grafo: calcula el alcance de la falla</span></div><div><b>02</b><span>Árbol: determina el bloqueo</span></div><div><b>03</b><span>Factores: calcula la criticidad</span></div><div><b>04</b><span>AVL + montículo: ordena los tickets</span></div><div><b>05</b><span>Dijkstra: asigna el técnico</span></div></div></section><section class='panel side-panel'><span class='overline'>TU UNIDAD</span><h2>").append(h(sol.getDepartamento().getNombre())).append("</h2><p class='muted'>").append(h(gestor.getAlmacen().getOrganigrama().obtenerRuta(sol.getDepartamento().getId()))).append("</p><div class='info-note'>Criticidad de tu departamento: <b>").append(sol.getCriticidadDepartamento()).append(" / 3</b></div></section></aside></div>");
        return marco(u,s,"Nuevo ticket","/nuevo-ticket",b.toString());
    }
    private static void optionProblema(StringBuilder b,TipoProblema t,String cat,String sub){b.append("<option value='").append(h(t.getId())).append("' data-cat='").append(h(cat)).append("' data-sub='").append(h(sub)).append("'>").append(h(t.getNombre())).append(" · Complejidad ").append(t.getComplejidad()).append("</option>");}

    private static String paginaTecnicos(Usuario u,Sesion s,Map<String,String> q) {
        if(u instanceof Solicitante) throw new SecurityException("Esta sección corresponde al equipo de soporte");
        StringBuilder b=new StringBuilder(encabezado("Equipo técnico","Personal, especialidades, cargas de trabajo y asignaciones del soporte.")); b.append(aviso(q));
        if(u instanceof Asignatario tec){
            b.append("<section class='hero small-hero'><div class='hero-copy'><span class='hero-tag'>TU ESPACIO DE TRABAJO</span><h2>Cola de atención personal</h2><p>Tienes ").append(tec.getCargaActiva()).append(" tickets activos y ").append(tec.getCantidadPorAtender()).append(" en espera de atención.</p></div><form method='post' action='/tecnicos/siguiente'>").append(csrf(s)).append("<button class='btn btn-light'>▶ Atender siguiente →</button></form></section>");
            List<Ticket> porAtender=new ArrayList<>();
            for (Ticket t:tec.listarPorAtender()) porAtender.add(t);
            b.append("<section class='panel'><div class='panel-heading'><div><h2>Ticketera personal por prioridad</h2><p>Índice AVL: puntaje descendente y llegada ascendente.</p></div></div>")
             .append(tablaTickets(porAtender,0)).append("</section>");
            Estructuras.RutaVisita ruta=gestor.getAsignacion().planificarRutaDeVisitas(tec);
            b.append("<section class='panel'><div class='panel-heading'><div><h2>Ruta sugerida de visitas</h2><p>Heurística del vecino más cercano del grafo de agencias.</p></div></div><div class='route-line'><span>")
             .append(h(ruta.getInicio())).append("</span>");
            int paradas=0;
            for (String parada:ruta.getParadas()) {b.append("<i>→</i><span>").append(h(parada)).append("</span>");paradas++;}
            if (paradas==0) b.append("<small>Sin visitas fuera de la agencia base por el momento.</small>");
            b.append("</div><div class='info-note'>Distancia acumulada estimada por el grafo: <b>").append(ruta.getDistanciaTotal()).append(" minutos</b>. No representa tráfico en tiempo real.</div></section>");
            b.append("<section class='panel'><div class='panel-heading'><h2>Todos mis tickets asignados</h2></div>")
             .append(tablaTickets(ticketsVisibles(u),0)).append("</section>");
        } else {
            b.append("<section class='metric-grid three'>").append(metrica("Técnicos",gestor.getUsuarios().listarTecnicos().getTamanio(),"♙","blue","Personal registrado"));
            b.append(metrica("Disponibles",gestor.getAsignacion().contarTecnicosDisponibles(),"✓","green","Según carga máxima"));
            b.append(metrica("En cola global",gestor.getAlmacen().getCantidadEnColaGlobal(),"◷","amber","Pendientes de asignación")).append("</section>");
            b.append("<section class='panel'><div class='panel-heading'><h2>Directorio del equipo</h2><p>Datos originales de ServicioUsuarios y ServicioAsignacion.</p></div><div class='team-grid'>");
            for(Asignatario t:gestor.getUsuarios().listarTecnicos()){
                b.append("<div class='team-card'><div class='team-profile'><span class='avatar big'>").append(iniciales(t.getNombreCompleto())).append("</span><div><b>").append(h(t.getNombreCompleto())).append("</b><small>").append(h(t.getEspecialidad().getEtiqueta())).append(" · ").append(h(t.getUsuarioRedBancaria())).append("</small></div></div>");
                b.append("<div class='team-stats'><span>Agencia <strong>").append(h(t.getIdAgenciaBase().replace("AG-",""))).append("</strong></span><span>Carga <strong>").append(t.getCargaActiva()).append(" / ").append(gestor.getAsignacion().getCargaMaxima()).append("</strong></span></div>");
                b.append("<div class='team-actions'><span class='status-dot ").append(t.isActivo()?"on":"off").append("'>").append(t.isActivo()?"Activo":"Inactivo").append("</span><form method='post' action='/tecnicos/estado'>").append(csrf(s)).append("<input type='hidden' name='id' value='").append(h(t.getIdUsuario())).append("'><input type='hidden' name='activo' value='").append(t.isActivo()?"no":"si").append("'><button class='btn btn-ghost btn-sm'>").append(t.isActivo()?"Desactivar":"Activar").append("</button></form></div></div>");
            }
            b.append("</div></section><section class='panel'><div class='panel-heading'><h2>Registrar nuevo técnico</h2><p>Alta administrada mediante ServicioUsuarios.java</p></div><form method='post' action='/tecnicos/crear' class='form-grid'>").append(csrf(s));
            b.append(campo("Nombre","nombre","text",true)).append(campo("Apellido","apellido","text",true)).append(campo("Cédula","cedula","text",true)).append(campo("Usuario de red","usuario","text",true));
            b.append(campo("Contraseña temporal (mínimo 8 caracteres)","clave","password",true));
            b.append("<label>Especialidad<select name='especialidad' required>");for(Especialidad e:Especialidad.values())b.append("<option value='").append(e.name()).append("'>").append(h(e.getEtiqueta())).append("</option>");b.append("</select></label><label>Agencia base<select name='agencia' required>");
            for(UnidadOrganizativa a:gestor.getAlmacen().getOrganigrama().listarPorTipo(TipoUnidad.AGENCIA))b.append("<option value='").append(h(a.getId())).append("'>").append(h(a.getNombre())).append("</option>");
            b.append("</select></label><div class='full'><button class='btn btn-primary'>+ Crear técnico</button></div></form></section>");
        }
        return marco(u,s,"Equipo técnico","/tecnicos",b.toString());
    }

    private static String paginaUsuarios(Usuario u,Sesion s,Map<String,String> q){
        exigirAdmin(u);
        StringBuilder b=new StringBuilder(encabezado("Usuarios del sistema","Administra el acceso y consulta los roles de todas las personas registradas."));
        b.append(aviso(q)).append("<section class='panel'><div class='panel-heading'><h2>Directorio de usuarios</h2><span class='count-tag'>").append(gestor.getAlmacen().getCantidadUsuarios()).append(" usuarios</span></div><div class='table-scroll'><table class='data-table'><thead><tr><th>Usuario</th><th>Usuario de red</th><th>Rol</th><th>Cuenta</th><th>Acción</th></tr></thead><tbody>");
        for(Usuario usuario:gestor.getUsuarios().listarTodos()){
            b.append("<tr><td><div class='user-cell'><span class='mini-avatar'>").append(iniciales(usuario.getNombreCompleto())).append("</span><div><strong>").append(h(usuario.getNombreCompleto())).append("</strong><small>").append(h(usuario.getIdUsuario())).append("</small></div></div></td><td>").append(h(usuario.getUsuarioRedBancaria())).append("</td><td><span class='chip'>").append(h(usuario.getRol().getEtiqueta())).append("</span></td><td>").append(usuario.estaBloqueado()?"<span class='pill red'>Bloqueada</span>":"<span class='pill green'>Activa</span>").append("</td><td>");
            if(usuario.estaBloqueado())b.append("<form method='post' action='/usuarios/desbloquear'>").append(csrf(s)).append("<input type='hidden' name='id' value='").append(h(usuario.getIdUsuario())).append("'><button class='btn btn-sm btn-outline'>Desbloquear</button></form>");
            else b.append("<span class='muted'>—</span>");
            b.append("</td></tr>");
        }
        b.append("</tbody></table></div></section>");
        return marco(u,s,"Usuarios","/usuarios",b.toString());
    }

    private static String paginaReportes(Usuario u,Sesion s,Map<String,String> q){
        ReporteSoporte r=esAdmin(u)?gestor.getReportes().generarGeneral():u instanceof Asignatario?gestor.getReportes().generarDeTecnico(u.getIdUsuario()):new ReporteSoporte(listaVisible(u),LocalDateTime.now());
        StringBuilder b=new StringBuilder(encabezado("Reportes y analítica","Métricas calculadas a partir de los tickets reales de tu ámbito de acceso."));
        b.append(aviso(q)).append("<section class='metric-grid'>").append(metrica("Total registrados",r.getTotalTickets(),"▤","blue","Casos acumulados"))
         .append(metrica("Casos activos",r.getActivos(),"◷","amber","Pendientes de cierre"))
         .append(metrica("Resueltos",r.getTotalResueltos(),"✓","green","Solución aplicada"))
         .append(metrica("SLA vencido",r.getVencidos(),"⚑","red","Requieren revisión")).append("</section>");
        b.append("<div class='two-cols'><section class='panel'><div class='panel-heading'><h2>Distribución por estado</h2></div><div class='bars'>");
        for(EstadoTicket e:EstadoTicket.values())b.append(barra(e.getEtiqueta(),r.getCantidadPorEstado(e),r.getTotalTickets(),"blue"));
        b.append("</div></section><section class='panel'><div class='panel-heading'><h2>Clasificación por prioridad</h2></div><div class='bars'>");
        for(NivelPrioridad n:NivelPrioridad.values())b.append(barra(n.getEtiqueta(),r.getCantidadPorNivel(n),r.getTotalTickets(),n==NivelPrioridad.CRITICA?"red":n==NivelPrioridad.ALTA?"amber":"green"));
        b.append("</div><div class='report-footer'><span>Incidencias <b>").append(r.getIncidencias()).append("</b></span><span>Requerimientos <b>").append(r.getRequerimientos()).append("</b></span><span>Escalados <b>").append(r.getEscalados()).append("</b></span></div></section></div>");
        b.append("<section class='panel'><div class='panel-heading'><h2>Indicadores de servicio</h2></div><div class='report-kpis'>").append(kpi("Cumplimiento del SLA",porcentaje(r.getPorcentajeCumplimientoSla()),"Tickets resueltos dentro del plazo")).append(kpi("Promedio de espera",minutos(r.getTiempoPromedioEspera()),"Tiempo previo al inicio de atención")).append(kpi("Promedio de resolución",minutos(r.getTiempoPromedioResolucion()),"Duración completa de cada caso")).append("</div></section>");
        return marco(u,s,"Reportes","/reportes",b.toString());
    }

    private static String paginaOrganizacion(Usuario u,Sesion s,Map<String,String> q){
        var org=gestor.getAlmacen().getOrganigrama();
        StringBuilder b=new StringBuilder(encabezado("Estructura organizacional","Jerarquía del banco gestionada con ArbolGeneral<T>."));b.append(aviso(q));
        b.append("<div class='metric-grid three'>").append(metrica("Zonas",org.listarPorTipo(TipoUnidad.ZONA).getTamanio(),"◎","blue","Regiones del banco"))
         .append(metrica("Agencias",org.listarPorTipo(TipoUnidad.AGENCIA).getTamanio(),"▦","green","Sedes registradas"))
         .append(metrica("Departamentos",org.listarPorTipo(TipoUnidad.DEPARTAMENTO).getTamanio(),"▤","amber","Con criticidad ponderada")).append("</div><section class='panel'><div class='panel-heading'><h2>Organigrama bancario</h2><p>Banco → Zona → Agencia → Departamento</p></div><div class='org-root'><span class='node-icon'>▣</span><strong>").append(h(org.getRaiz().getNombre())).append("</strong></div><div class='org-grid'>");
        for(UnidadOrganizativa zona:org.listarHijos(DatosIniciales.ID_BANCO)){
            b.append("<div class='org-zone'><h3>◎ ").append(h(zona.getNombre())).append("</h3>");
            for(UnidadOrganizativa agencia:org.listarHijos(zona.getId())){
                b.append("<details class='org-agency' open><summary>▦ ").append(h(agencia.getNombre())).append("</summary><div class='org-depts'>");
                for(UnidadOrganizativa d:org.listarHijos(agencia.getId()))b.append("<div><span>").append(h(d.getNombre())).append("</span><small>Criticidad ").append(d.getCriticidad()).append("/3</small></div>");
                b.append("</div></details>");
            }b.append("</div>");
        }
        b.append("</div></section>");
        return marco(u,s,"Organización","/organizacion",b.toString());
    }

    private static String paginaInfra(Usuario u,Sesion s,Map<String,String> q){
        Infraestructura inf=gestor.getAlmacen().getInfraestructura();
        StringBuilder b=new StringBuilder(encabezado("Infraestructura tecnológica","Equipos conectados por dependencias: alcance de fallas mediante grafos dirigidos."));
        b.append(aviso(q)).append("<section class='metric-grid three'>").append(metrica("Equipos",inf.getCantidadEquipos(),"▣","blue","Nodos de la red"))
         .append(metrica("Agencias",gestor.getAlmacen().getRedAgencias().getCantidadAgencias(),"◎","green","Grafo ponderado"))
         .append(metrica("Conexiones",gestor.getAlmacen().getRedAgencias().getCantidadConexiones(),"⤳","amber","Rutas entre agencias")).append("</section>");
        b.append("<section class='panel'><div class='panel-heading'><h2>Mapa lógico de dependencias</h2><p>Servidor central → Switch → Cajeros / POS / Estaciones → Impresoras</p></div><div class='network-diagram'><div class='network-core'>▣<span>Servidor core</span></div><div class='network-line'></div><div class='network-row'>");
        for(UnidadOrganizativa a:gestor.getAlmacen().getOrganigrama().listarPorTipo(TipoUnidad.AGENCIA))b.append("<div class='network-node'><strong>").append(h(a.getNombre().replace("Agencia ",""))).append("</strong><small>SW · ATM · POS · PC · IMP</small></div>");
        b.append("</div></div><p class='muted'>Representación esquemática del grafo contenido en Infraestructura.java.</p></section>");
        b.append("<section class='panel'><div class='panel-heading'><h2>Inventario y alcance de impacto</h2><p>La cantidad de equipos afectados se calcula recorriendo el grafo.</p></div><div class='table-scroll'><table class='data-table'><thead><tr><th>Equipo</th><th>Identificador</th><th>Agencia</th><th>Dependencias afectadas</th><th>Alcance</th></tr></thead><tbody>");
        for(Equipo e:inf.listarEquipos()){
            ImpactoFalla a=inf.analizarFalla(e.getId());
            b.append("<tr><td><strong>").append(h(e.getNombre())).append("</strong></td><td><code>").append(h(e.getId())).append("</code></td><td>").append(h(e.getIdAgencia())).append("</td><td>").append(a.getCantidadAfectados()).append(" equipos</td><td>").append(a.getAlcance()).append("/3</td></tr>");
        }
        b.append("</tbody></table></div></section>");
        return marco(u,s,"Infraestructura","/infraestructura",b.toString());
    }

    private static String paginaSla(Usuario u,Sesion s,Map<String,String> q){
        List<Ticket> vencidos=new ArrayList<>(),porVencer=new ArrayList<>();
        for(Ticket t:gestor.getSla().listarVencidos())if(visible(u,t))vencidos.add(t);
        for(Ticket t:gestor.getSla().listarPorVencer(24))if(visible(u,t))porVencer.add(t);
        StringBuilder b=new StringBuilder(encabezado("Monitoreo SLA","Control de plazos mediante el índice AVL de vencimientos y la red de escalamiento."));b.append(aviso(q));
        b.append("<section class='metric-grid three'>").append(metrica("Vencidos",vencidos.size(),"⚑","red","Por fuera del plazo"))
         .append(metrica("Por vencer (24 h)",porVencer.size(),"◷","amber","Próximos a vencer"))
         .append(metrica("En cola global",esAdmin(u)?gestor.getAlmacen().getCantidadEnColaGlobal():contarEnCola(u),"▥","blue","Sin técnico asignado")).append("</section>");
        b.append("<section class='panel'><div class='panel-heading'><div><h2>Ruta de escalamiento</h2><p>Los niveles se actualizan al revisar las incidencias vencidas.</p></div>");
        if(esAdmin(u))b.append("<form method='post' action='/sla/revisar'>").append(csrf(s)).append("<button class='btn btn-primary'>↻ Revisar y escalar ahora</button></form>");
        b.append("</div><div class='escalation'><span>Nivel 1<small>Soporte inicial</small></span><i>→</i><span>Nivel 2<small>Soporte avanzado</small></span><i>→</i><span>Especialista<small>Escalamiento</small></span><i>→</i><span>Administrador<small>Último nivel</small></span></div></section>");
        b.append("<section class='panel'><div class='panel-heading'><h2>Tickets vencidos</h2></div>").append(tablaTickets(vencidos,0)).append("</section><section class='panel'><div class='panel-heading'><h2>Próximos a vencer</h2></div>").append(tablaTickets(porVencer,0)).append("</section>");
        return marco(u,s,"SLA","/sla",b.toString());
    }

    private static String paginaPerfil(Usuario u,Sesion s,Map<String,String> q){
        StringBuilder b=new StringBuilder(encabezado("Mi perfil","Datos de tu cuenta y preferencias de seguridad."));b.append(aviso(q));
        b.append("<div class='two-cols'><section class='panel'><div class='profile-banner'><span class='avatar profile-avatar'>").append(iniciales(u.getNombreCompleto())).append("</span><div><h2>").append(h(u.getNombreCompleto())).append("</h2><p>").append(h(u.getRol().getEtiqueta())).append("</p></div></div><div class='facts-grid'>").append(fact("Identificador",u.getIdUsuario())).append(fact("Usuario de red",u.getUsuarioRedBancaria())).append(fact("Cédula",u.getCedula())).append(fact("Intentos disponibles",String.valueOf(u.getIntentosRestantes()))).append("</div></section>");
        b.append("<section class='panel'><div class='panel-heading'><h2>Cambiar contraseña</h2></div><form method='post' action='/perfil/clave' class='form-stack'>").append(csrf(s));
        b.append(campo("Contraseña actual","actual","password",true)).append(campo("Nueva contraseña (8+ caracteres)","nueva","password",true)).append(campo("Confirmar contraseña","confirmar","password",true));
        b.append("<button class='btn btn-primary'>Actualizar contraseña</button></form></section></div>");
        if(esAdmin(u)) b.append("<section class='panel'><div class='panel-heading'><h2>Copia de seguridad</h2></div><p class='muted'>Este prototipo guarda los datos en un archivo binario mediante ArchivoSoporte.java. Descarga el archivo para conservar un respaldo local.</p><a class='btn btn-outline' href='/respaldo'>↓ Descargar datos_sistema.dat</a></section>");
        return marco(u,s,"Mi perfil","/perfil",b.toString());
    }

    // ─── Elementos de presentación ──────────────────────────────────────────
    /** HTML base separado del backend para facilitar el trabajo en Visual Studio Code. */
    private static String marco(Usuario u, Sesion s, String titulo, String activo, String contenido) {
        StringBuilder nav = new StringBuilder();
        nav.append("<div class='sidebar-caption'>ESPACIO DE TRABAJO</div><nav class='nav'>");
        nav.append(navega("/inicio", "▦", "Panel principal", activo));
        nav.append(navega("/tickets", "▤", "Gestión de tickets", activo));
        if (u instanceof Solicitante) nav.append(navega("/nuevo-ticket", "＋", "Nuevo ticket", activo));
        if (esAdmin(u) || u instanceof Asignatario) {
            nav.append(navega("/tecnicos", "♙", esAdmin(u) ? "Equipo técnico" : "Mi trabajo", activo));
        }
        if (esAdmin(u)) nav.append(navega("/usuarios", "♧", "Usuarios", activo));
        nav.append("<div class='nav-divider'></div><div class='sidebar-caption'>MONITOREO Y CONTROL</div>");
        nav.append(navega("/sla", "◷", "Monitor SLA", activo));
        nav.append(navega("/reportes", "▥", "Reportes", activo));
        nav.append(navega("/organizacion", "◎", "Organización", activo));
        nav.append(navega("/infraestructura", "▣", "Infraestructura", activo));
        nav.append("<div class='nav-divider'></div><div class='sidebar-caption'>CUENTA</div>");
        nav.append(navega("/perfil", "⚙", "Mi perfil", activo));
        nav.append("</nav>");

        return plantilla("base.html")
            .replace("{{TITLE}}", h(titulo))
            .replace("{{NAV}}", nav.toString())
            .replace("{{USER}}", h(u.getNombreCompleto()))
            .replace("{{ROL}}", h(u.getRol().getEtiqueta()))
            .replace("{{INITIALS}}", iniciales(u.getNombreCompleto()))
            .replace("{{CSRF}}", csrf(s))
            .replace("{{BODY}}", contenido);
    }

    private static String plantilla(String nombre) {
        try {
            return Files.readString(Path.of("web", "plantillas", nombre), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("No se encontró la plantilla HTML: " + nombre, ex);
        }
    }

    private static String documento(String titulo,String contenido){return "<!doctype html><html lang='es'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><meta name='color-scheme' content='light'><title>"+h(titulo)+" · Banco Andino</title><link rel='stylesheet' href='/assets/estilos.css'><script defer src='/assets/app.js'></script></head><body>"+contenido+"</body></html>";}
    private static String navega(String href,String simbolo,String texto,String activo){return "<a href='"+href+"' class='nav-link "+(activo.equals(href)?"selected":"")+"'><span class='nav-icon'>"+simbolo+"</span>"+h(texto)+(activo.equals(href)?"<span class='nav-active-dot'></span>":"")+"</a>";}
    private static String encabezado(String nombre,String descripcion){return "<div class='eyebrow'>CENTRO DE OPERACIONES · SOPORTE TI</div><div class='page-heading'><div><h1>"+h(nombre)+"</h1><p>"+h(descripcion)+"</p></div></div>";}
    private static String metrica(String titulo,int valor,String icono,String color,String aclaracion){return "<div class='metric-card'><div class='metric-top'><span class='metric-icon "+color+"'>"+icono+"</span><span class='metric-growth'>● En tiempo real</span></div><div class='metric-num' data-counter='"+valor+"'>"+valor+"</div><strong>"+h(titulo)+"</strong><small>"+h(aclaracion)+"</small></div>";}
    private static String atajo(String titulo,String sub,String url,String icon,String color){return "<a href='"+url+"' class='quick-card'><span class='quick-icon "+color+"'>"+icon+"</span><span class='quick-text'><b>"+h(titulo)+"</b><small>"+h(sub)+"</small></span><span class='quick-arrow'>↗</span></a>";}
    private static String tablaTickets(List<Ticket> lista,int limite){
        if(lista.isEmpty())return "<div class='empty-state'><span class='empty-ico'>▤</span><h3>Aún no hay tickets</h3><p>Las solicitudes aparecerán aquí cuando se registren.</p></div>";
        StringBuilder b=new StringBuilder("<div class='table-scroll'><table class='data-table tickets-table'><thead><tr><th>Ticket</th><th>Solicitante</th><th>Prioridad</th><th>Estado</th><th>Fecha</th><th></th></tr></thead><tbody>");
        int c=0;
        for(Ticket t:lista){if(limite>0&&c>=limite)break;c++;
            b.append("<tr data-search='").append(h((t.getCodigoTicket()+" "+t.getTitulo()+" "+t.getSolicitante().getNombreCompleto()).toLowerCase(Locale.ROOT))).append("' data-status='").append(h(t.getEstado().getEtiqueta())).append("' data-type='").append(h(t.getTipoTicket())).append("'><td><div class='ticket-cell'><span class='ticket-icon'>").append(t instanceof TicketIncidencia?"⚡":"▧").append("</span><div><a href='/ticket?codigo=").append(enc(t.getCodigoTicket())).append("'><strong>").append(h(t.getTitulo())).append("</strong></a><small>").append(h(t.getCodigoTicket())).append(" · ").append(h(t.getTipoTicket())).append("</small></div></div></td><td>").append(h(t.getSolicitante().getNombreCompleto())).append("</td><td>").append(pillPrioridad(t.getNivelPrioridad())).append("</td><td>").append(pillEstado(t.getEstado())).append("</td><td class='nowrap'>").append(fecha(t.getFechaCreacion())).append("</td><td><a class='table-action' href='/ticket?codigo=").append(enc(t.getCodigoTicket())).append("'>Ver detalle ↗</a></td></tr>");
        }
        b.append("</tbody></table><p class='no-filter-results' id='noFilterResults' hidden>No hay tickets que coincidan con esos filtros.</p></div>");return b.toString();
    }
    private static String pillEstado(EstadoTicket e){String tipo=switch(e){case RESUELTO,CERRADO->"green";case EN_PROGRESO,ASIGNADO->"blue";case CANCELADO->"red";default->"amber";};return "<span class='pill "+tipo+"'><i></i>"+h(e.getEtiqueta())+"</span>";}
    private static String pillPrioridad(NivelPrioridad n){String tipo=switch(n){case CRITICA->"red";case ALTA->"amber";case MEDIA->"blue";case BAJA->"green";};return "<span class='pill "+tipo+"'>"+h(n.getEtiqueta())+"</span>";}
    private static String fact(String key,String val){return "<div class='fact'><span>"+h(key)+"</span><strong>"+h(val)+"</strong></div>";}
    private static String factor(String name,int value){return "<div class='factor'><span>"+h(name)+"</span><b>"+value+"<small>/3</small></b><div class='bar-track'><i style='width:"+(value*100/3)+"%'></i></div></div>";}
    private static String barra(String titulo,int valor,int total,String color){return "<div class='chart-row'><div class='chart-label'><b>"+h(titulo)+"</b><span>"+valor+"</span></div><div class='chart-track'><span class='fill "+color+"' style='width:"+(total==0?0:valor*100/total)+"%'></span></div></div>";}
    private static String kpi(String titulo,String numero,String sub){return "<div class='kpi'><span>"+h(titulo)+"</span><strong>"+h(numero)+"</strong><small>"+h(sub)+"</small></div>";}
    private static String campo(String label,String name,String type,boolean required){return "<label>"+h(label)+"<input type='"+type+"' name='"+name+"' "+(required?"required":"")+" "+(type.equals("password")?"minlength='8'":"")+" placeholder='"+h(label)+"'></label>";}
    private static String errorPagina(Usuario u,Sesion s,String titulo,String sub,String href,Map<String,String>q){return marco(u,s,titulo,"",encabezado(titulo,sub)+aviso(q)+"<a class='btn btn-primary' href='"+href+"'>← Volver</a>");}
    private static String aviso(Map<String,String> q){String ok=q.get("ok"),error=q.get("error");if(ok!=null)return "<div class='alert success' role='status'>✓ "+h(ok)+"</div>";if(error!=null)return "<div class='alert error' role='alert'>⚠ "+h(error)+"</div>";return "";}
    private static String csrf(Sesion s){return "<input type='hidden' name='csrf' value='"+h(s.csrf)+"'>";}
    private static String fecha(LocalDateTime t){return t==null?"—":h(t.format(FECHA));}
    private static String porcentaje(double n){return n<0?"Sin datos":String.format(Locale.US,"%.1f%%",n);}
    private static String minutos(double n){return n<0?"Sin datos":String.format(Locale.US,"%.0f min",n);}
    private static String iniciales(String nombre){String[] a=nombre.trim().split("\\s+");return h((a[0].substring(0,1)+(a.length>1?a[1].substring(0,1):"" )).toUpperCase(Locale.ROOT));}

    // ─── Autorización, persistencia y HTTP ──────────────────────────────────
    private static List<Ticket> ticketsVisibles(Usuario u){
        List<Ticket> ts=new ArrayList<>();
        for(Ticket t:gestor.getAlmacen().listarTicketsPorCodigoDescendente())if(visible(u,t))ts.add(t);
        return ts;
    }
    private static Estructuras.ListaEnlazada<Ticket> listaVisible(Usuario u){var l=new Estructuras.ListaEnlazada<Ticket>();for(Ticket t:ticketsVisibles(u))l.agregar(t);return l;}
    private static boolean visible(Usuario u,Ticket t){return esAdmin(u) || t.getSolicitante().getIdUsuario().equals(u.getIdUsuario()) || u instanceof Asignatario && t.getAsignatario()!=null&&t.getAsignatario().getIdUsuario().equals(u.getIdUsuario());}
    private static boolean esAdmin(Usuario u){return u.getRol()==RolUsuario.ADMINISTRADOR;}
    private static void exigirAdmin(Usuario u){if(!esAdmin(u))throw new SecurityException("Solo el administrador puede ingresar a esta sección");}
    private static void exigirSolicitante(Usuario u){if(!(u instanceof Solicitante))throw new SecurityException("Solo el solicitante puede registrar tickets");}
    private static void exigirTecnico(Usuario u){if(!(u instanceof Asignatario))throw new SecurityException("Solo el técnico asignado puede realizar esta acción");}
    private static int contarEnCola(Usuario u){int n=0;for(Ticket t:gestor.getAlmacen().listarColaGlobal())if(visible(u,t))n++;return n;}

    //private static Sesion sesion(HttpExchange x){String id=obtenerCookie(x);return id==null?null:SESIONES.get(id);}

    private static Sesion sesion(HttpExchange x){
        String id = obtenerCookie(x);
        if(id==null)return null;
        Sesion s = SESIONES.get(id);
        if(s==null) return null;
        long ahora=System.currentTimeMillis();
        Long ultima = ACTIVIDAD.get(id);
        if(ultima !=null && ahora - ultima > CADUCIDAD_MS){
            SESIONES.remove(id);
            ACTIVIDAD.remove(id);
            return null;
        }
        ACTIVIDAD.put(id, ahora);
        return s;
    }

    private static String obtenerCookie(HttpExchange x){for(String h:x.getRequestHeaders().getOrDefault("Cookie",List.of()))for(String part:h.split(";")){String p=part.trim();if(p.startsWith(COOKIE+"="))return p.substring((COOKIE+"=").length());}return null;}
    private static Map<String,String> formulario(HttpExchange x)throws IOException {
        String ct=x.getRequestHeaders().getFirst("Content-Type");
        if(ct==null || !ct.startsWith("application/x-www-form-urlencoded"))throw new IllegalArgumentException("Formato de formulario no admitido");
        byte[] body=x.getRequestBody().readNBytes(65537);
        if(body.length>65536)throw new IllegalArgumentException("El formulario es demasiado grande");
        return parametros(new String(body,StandardCharsets.UTF_8));
    }
    private static Map<String,String> parametros(String datos){Map<String,String> m=new HashMap<>();if(datos==null||datos.isEmpty())return m;for(String part:datos.split("&")){String[] pair=part.split("=",2);m.put(URLDecoder.decode(pair[0],StandardCharsets.UTF_8),pair.length==2?URLDecoder.decode(pair[1],StandardCharsets.UTF_8):"");}return m;}
    private static String valor(Map<String,String> map,String k){return map.getOrDefault(k,"").trim();}
    private static String h(String text){if(text==null)return "";return text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");}
    private static String enc(String s){return URLEncoder.encode(s==null?"":s,StandardCharsets.UTF_8);}
    private static void redirigir(HttpExchange x,String ruta)throws IOException{x.getResponseHeaders().set("Location",ruta);x.sendResponseHeaders(303,-1);}
    private static void enviar(HttpExchange x,int estado,String html)throws IOException{
        byte[] bytes=html.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type","text/html; charset=UTF-8");
        x.getResponseHeaders().set("Cache-Control","no-store");
        x.getResponseHeaders().set("X-Content-Type-Options","nosniff");
        x.getResponseHeaders().set("X-Frame-Options","DENY");
        x.getResponseHeaders().set("Content-Security-Policy",
            "default-src 'self' ; style-src 'self' 'unsafe-inline'; script-src 'self' ; img-src 'self' data:; frame-ancestors 'none'");
        x.sendResponseHeaders(estado,bytes.length);
        try(OutputStream out=x.getResponseBody()){out.write(bytes);}
    }
    private static void backup(HttpExchange x)throws IOException{
        gestor.guardarSiHayCambios();byte[] data=Files.readAllBytes(DATA_FILE);
        x.getResponseHeaders().set("Content-Type","application/octet-stream");
        x.getResponseHeaders().set("Content-Disposition","attachment; filename=datos_sistema.dat");
        x.sendResponseHeaders(200,data.length);try(OutputStream out=x.getResponseBody()){out.write(data);}
    }
}
