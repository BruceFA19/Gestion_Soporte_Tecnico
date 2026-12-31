# Banco Andino · Sistema web de soporte técnico bancario

**Prototipo universitario funcional basado en el ZIP "Proyecto Estructuras" y el documento "cambios ed.docx".**

La web usa las **clases Java originales** (carpetas `Servicios`, `Estructuras`, `modelo`, `Persistencia`, etc.) para autenticación, usuarios, tickets, asignación, reportes y guardado. Se añadió `src/web/ServidorWeb.java` como adaptador HTTP; el proyecto original de consola sigue disponible en `src/main/Main.java`.

## 1. Ejecutar en Windows

1. Instala **Java JDK 17 o posterior**. Compruébalo en Símbolo del sistema con `java -version` y `javac -version`.
2. Descomprime el ZIP en una carpeta, por ejemplo `Documentos/Banco_Andino_Web_Final`.
3. Haz doble clic en **`INICIAR_EN_WINDOWS.bat`**.
4. El navegador abrirá **http://localhost:8080**. Si no se abre automáticamente, escribe esa dirección a mano.
5. Mantén abierta la ventana de **Servidor Banco Andino** mientras utilizas la web; para detener el servidor, usa `Ctrl + C` en esa ventana.

**Importante:** no abras `web/plantillas/acceso.html` con doble clic ni uses *Live Server* para probar todo el sistema. El Java ejecuta el servidor y agrega los datos dinámicos a las páginas.

### Si el puerto 8080 está ocupado

Desde una terminal abierta en la carpeta del proyecto:

```cmd
javac -encoding UTF-8 -d build -sourcepath src src\web\ServidorWeb.java
java -cp build web.ServidorWeb 8081
```

Después abre http://localhost:8081.

## 2. Ejecutar desde Visual Studio Code

Abre **la carpeta completa**. Puedes modificar el diseño en `web/plantillas/` y `web/assets/`. Necesitas un JDK configurado (extensiones de Java recomendadas). Para ejecutar, usa la terminal integrada y los comandos anteriores; no se necesita Tomcat, Maven, Spring, MySQL ni servidor externo.

En Linux/macOS, desde la terminal: `./iniciar_linux_mac.sh`.

## 3. Credenciales reales del proyecto Java de demostración

| Rol | Usuario de red | Contraseña |
|---|---|---|
| Administrador | `admin` | `Admin2026` |
| Técnico (hardware) | `cmora` | `Demo2026` |
| Técnico (redes) | `lvera` | `Demo2026` |
| Técnico (software) | `asalazar` | `Demo2026` |
| Técnico (general) | `mjimenez` | `Demo2026` |
| Solicitante (Machala) | `atorres` | `Demo2026` |
| Solicitante (Quito) | `lparedes` | `Demo2026` |
| Solicitante (Piñas) | `rcabrera` | `Demo2026` |

Estas cuentas **sí provienen** de `DatosIniciales.java`. No son credenciales reales de ningún banco.

## 4. Distribución de archivos

```text
Banco_Andino_Web_Final/
├── INICIAR_EN_WINDOWS.bat        <- compila y abre servidor
├── iniciar_linux_mac.sh
├── LEEME_PRIMERO.md
├── web/
│   ├── plantillas/
│   │   ├── acceso.html           <- login, HTML editable
│   │   ├── registro.html         <- creación de solicitantes
│   │   └── base.html             <- menú, cabecera, pie y contenedor
│   └── assets/
│       ├── estilos.css           <- colores, tarjetas, hover y responsive
│       └── app.js                <- interacción de filtros y desplegables
├── src/
│   ├── web/ServidorWeb.java      <- rutas HTTP + presentación de datos
│   ├── Estructuras/              <- AVL, montículo, grafos, árboles...
│   ├── Servicios/                <- lógica Java ORIGINAL
│   ├── modelo/                   <- clases originales
│   ├── Persistencia/             <- almacenamiento en archivo
│   ├── Presentacion/             <- consola original
│   └── main/                     <- acceso consola original
├── data/                         <- se crea datos_sistema.dat
└── build/                        <- se crea al compilar, no editar
```

Los formularios envían peticiones al **servidor Java**. Java arma las partes de HTML que dependen del rol y de los datos reales, inyectándolas en las plantillas. `app.js` únicamente mejora la interacción del navegador: no guarda datos ni decide prioridades.

## 5. Funciones incluidas

- **Inicio de sesión real:** usuario de red y contraseña contra `ServicioUsuarios`; bloqueo según lógica original, sesiones con cookie HTTPOnly, cerrar sesión.
- **Registro de solicitantes:** departamento seleccionado del organigrama real.
- **Panel por rol:** estadísticas, actividades recientes y accesos rápidos.
- **Tickets:** alta de incidencias y requerimientos, estados, búsqueda, búsqueda por rango de códigos con AVL, detalles, historial, comentarios, cierre, cancelación, reapertura y resolución según permisos.
- **Clasificación:** categoría → subcategoría → problema desde `Catalogo.java`.
- **Triage:** preguntas sí/no; nivel de bloqueo calculado de forma consistente con `TriageBloqueo.java`.
- **Prioridad:** cálculo real de 4 factores en `FactoresPrioridad.java` (4–12 puntos), SLA asociado.
- **Infraestructura:** inventario de equipos y alcance calculado mediante el grafo de dependencias.
- **Asignación:** el servicio Java original asigna automáticamente usando Dijkstra, carga y especialidad; el administrador puede consultar candidatos y reasignar.
- **Técnicos:** cola personal ordenada, atender siguiente, poner en espera, reanudar, resolver, ruta de visitas con vecino más cercano, registro/activación/desactivación por administrador.
- **SLA:** vencidos y por vencer indexados por AVL; administrador puede ejecutar revisión y escalamiento mediante la red dirigida.
- **Organización:** organigrama expandible de zonas, agencias y departamentos, con criticidad.
- **Reportes:** totales, prioridades, estados, promedios y cumplimiento a partir de `ServicioReportes` y `ReporteSoporte`.
- **Usuarios y perfil:** directorio de usuarios para administrador, desbloquear cuentas, cambiar contraseña, descargar el archivo de datos.

## 6. Datos, copias y modo limpio

La app guarda automáticamente los cambios en **`data/datos_sistema.dat`** utilizando el sistema original `ArchivoSoporte.java`; también puede tener una copia `.bak`. Al primer inicio crea los usuarios de ejemplo y **7 tickets de demostración** mediante los métodos Java originales. La pantalla los identifica como datos de un prototipo académico.

Para comenzar sin esos siete tickets:
1. **Detén el servidor.**
2. Mueve la carpeta `data/` a un lugar seguro (si ya tienes información importante).
3. Ejecuta manualmente `java -cp build web.ServidorWeb 8080 --limpio`. Se generan las cuentas iniciales, sin tickets.

Para continuar con datos propios desde el proyecto original, detén ambos programas y copia una versión compatible del archivo `datos_sistema.dat` a `data/`, conservando una copia de seguridad. No abras al mismo tiempo la consola y la web sobre el mismo archivo.

## 7. Correspondencia con el documento de cambios

| Estructura del documento | Implementación reflejada en la web |
|---|---|
| AVL índice por código | Lista en orden, consulta por rango de códigos |
| AVL de vencimientos | Monitor SLA (vencidos y por vencer) |
| AVL personal de técnico | Ticketera por prioridad en la vista del técnico |
| Montículo binario | Cola global, invocada por asignación de los servicios originales |
| Árbol general organizacional | Zonas / agencias / departamentos y criticidad |
| Árbol general catálogo | Desplegables en cascada de incidencias |
| Árbol de decisión | Triage sí/no de nuevas incidencias |
| Grafo infraestructura (BFS/DFS) | Equipo afectado y alcance de la falla |
| Grafo agencias (Dijkstra) | Asignación y evaluación de candidatos |
| Red de escalamiento | Revisión de SLA para el administrador |
| Ruta vecino más cercano | Ruta del técnico en su página de trabajo |
| Dependencias entre tickets / orden topológico | **No aparece un servicio persistente de dependencias entre tickets en el ZIP proporcionado**. Se mantiene como función pendiente de integrar; no se presenta como operativa. |

## 8. Alcance y seguridad

**Este es un prototipo local universitario**, no un software listo para operar con información bancaria real. Aunque la contraseña se verifica mediante las clases originales, faltan medidas de producción como HTTPS, gestión segura y caducidad de sesiones, auditoría de seguridad avanzada, almacenamiento empresarial, pruebas de carga y políticas corporativas. **No lo publiques directamente en internet.**

También las pantallas HTML se generan de forma dinámica desde el código Java: editar una plantilla cambia la estructura común, y editar `ServidorWeb.java` cambia la composición de formularios, tablas y páginas. Todos los archivos nuevos están organizados con saltos de línea para VS Code.
