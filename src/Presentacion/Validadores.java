package Presentacion;

import Servicios.ServicioUsuarios;

public final class Validadores {

    public static final String CORRECTO = "";

    private Validadores() {
    }

    public static boolean hayError(String mensaje) {
        return mensaje != null && !mensaje.isEmpty();
    }

    public static String validarTexto(String texto, String campo, int minimo, int maximo) {
        String limpio = (texto == null) ? "" : texto.trim();
        if (limpio.isEmpty()) {
            return campo + " es obligatorio";
        }
        if (limpio.length() < minimo) {
            return campo + " debe tener al menos " + minimo + " caracteres";
        }
        if (limpio.length() > maximo) {
            return campo + " no puede pasar de " + maximo + " caracteres (tiene " + limpio.length() + ")";
        }
        return CORRECTO;
    }

    public static String validarEntero(String texto, String campo, int minimo, int maximo) {
        Integer valor = leerEntero(texto);
        if (valor == null) {
            return campo + " debe ser un número entero entre " + minimo + " y " + maximo;
        }
        if (valor < minimo || valor > maximo) {
            return campo + " debe estar entre " + minimo + " y " + maximo + " (escribió " + valor + ")";
        }
        return CORRECTO;
    }

    public static Integer leerEntero(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        int inicio = (!limpio.isEmpty() && (limpio.charAt(0) == '-' || limpio.charAt(0) == '+')) ? 1 : 0;
        if (limpio.length() == inicio || limpio.length() - inicio > 9) {
            return null;
        }
        int valor = 0;
        for (int i = inicio; i < limpio.length(); i++) {
            char c = limpio.charAt(i);
            if (c < '0' || c > '9') {
                return null;
            }
            valor = valor * 10 + (c - '0');
        }
        return (inicio == 1 && limpio.charAt(0) == '-') ? -valor : valor;
    }

    public static String validarSeleccion(String idElegido, String campo) {
        return (idElegido == null || idElegido.isBlank()) ? "Seleccione " + campo : CORRECTO;
    }

    public static String validarNombre(String texto, String campo) {
        String largo = validarTexto(texto, campo, 2, 40);
        if (hayError(largo)) {
            return largo;
        }
        String limpio = texto.trim();
        for (int i = 0; i < limpio.length(); i++) {
            char c = limpio.charAt(i);
            if (!Character.isLetter(c) && c != ' ' && c != '\'' && c != '-') {
                return campo + " solo puede tener letras, espacios, apóstrofe y guion";
            }
        }
        return CORRECTO;
    }

    public static String validarCedula(String texto) {
        String limpio = (texto == null) ? "" : texto.trim();
        if (limpio.isEmpty()) {
            return "La cédula es obligatoria";
        }
        if (limpio.length() != 10) {
            return "La cédula debe tener 10 dígitos";
        }
        for (int i = 0; i < 10; i++) {
            if (limpio.charAt(i) < '0' || limpio.charAt(i) > '9') {
                return "La cédula solo puede tener dígitos";
            }
        }
        int provincia = (limpio.charAt(0) - '0') * 10 + (limpio.charAt(1) - '0');
        if ((provincia < 1 || provincia > 24) && provincia != 30) {
            return "La cédula tiene un código de provincia inválido (" + limpio.substring(0, 2) + ")";
        }
        if (limpio.charAt(2) - '0' > 5) {
            return "La cédula no es válida: el tercer dígito debe ser menor que 6";
        }
        int suma = 0;
        for (int i = 0; i < 9; i++) {
            int producto = (limpio.charAt(i) - '0') * ((i % 2 == 0) ? 2 : 1);
            suma += (producto > 9) ? producto - 9 : producto;
        }
        int verificador = (10 - suma % 10) % 10;
        return (verificador == limpio.charAt(9) - '0') ? CORRECTO : "La cédula no es válida: el dígito verificador no coincide";
    }

    public static String validarUsuarioRed(String texto) {
        String largo = validarTexto(texto, "El usuario de red", 3, 20);
        if (hayError(largo)) {
            return largo;
        }
        String limpio = texto.trim();
        for (int i = 0; i < limpio.length(); i++) {
            char c = limpio.charAt(i);
            boolean permitido = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '.' || c == '-' || c == '_';
            if (!permitido) {
                return "El usuario de red solo puede tener letras sin tilde, dígitos, punto, guion y guion bajo";
            }
        }
        return CORRECTO;
    }

    public static String validarContrasena(String texto) {
        if (texto == null || texto.isEmpty()) {
            return "La contraseña es obligatoria";
        }
        if (texto.length() < ServicioUsuarios.LARGO_MINIMO_CONTRASENA) {
            return "La contraseña debe tener al menos " + ServicioUsuarios.LARGO_MINIMO_CONTRASENA + " caracteres";
        }
        if (texto.length() > 64) {
            return "La contraseña no puede pasar de 64 caracteres";
        }
        boolean hayLetra = false;
        boolean hayDigito = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            hayLetra |= Character.isLetter(c);
            hayDigito |= Character.isDigit(c);
        }
        return (hayLetra && hayDigito) ? CORRECTO : "La contraseña debe combinar letras y números";
    }

    public static String validarConfirmacion(String contrasena, String confirmacion) {
        if (confirmacion == null || confirmacion.isEmpty()) {
            return "Repita la contraseña";
        }
        return confirmacion.equals(contrasena) ? CORRECTO : "Las contraseñas no coinciden";
    }

    public static String validarTitulo(String texto) {
        return validarTexto(texto, "El título", 5, 80);
    }

    public static String validarDescripcion(String texto) {
        return validarTexto(texto, "La descripción", 10, 500);
    }

    public static String validarMotivo(String texto) {
        return validarTexto(texto, "El motivo", 5, 200);
    }

    public static String validarSolucion(String texto) {
        return validarTexto(texto, "La solución aplicada", 5, 500);
    }

    public static String validarComentario(String texto) {
        return validarTexto(texto, "El comentario", 2, 300);
    }

    public static String validarBloqueo(String texto) {
        return validarEntero(texto, "El nivel de bloqueo", 1, 3);
    }

    public static String validarCriticidad(String texto) {
        return validarEntero(texto, "La criticidad", 1, 3);
    }

    public static String validarNombreDepartamento(String texto) {
        return validarTexto(texto, "El nombre del departamento", 3, 40);
    }

    public static String validarCodigoTicket(String texto) {
        if (texto == null || texto.isBlank()) {
            return "Escriba el código del ticket";
        }
        return (modelo.Tickets.Ticket.extraerSecuencia(texto) > 0) ? CORRECTO : "El código debe tener la forma TCK-001";
    }
}
