package ni.edu.uam.rinkong.service;

import java.util.regex.Pattern;

/**
 * Reglas de formato de los datos del huésped. Cada método devuelve el mensaje de error,
 * o null si el valor es válido. Se usan en la pantalla (mensaje junto al campo)
 * y en el servicio (para que nunca se guarde un dato inválido).
 */
public final class Validaciones {

    private static final Pattern CORREO =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+?[0-9 ()-]+$");
    // Cédula nicaragüense: 001-010190-0001A (con o sin guiones)
    private static final Pattern CEDULA = Pattern.compile("^\\d{3}-?\\d{6}-?\\d{4}[A-Za-z]$");
    // Pasaporte u otro documento: letras, números y guiones
    private static final Pattern DOCUMENTO = Pattern.compile("^[A-Za-z0-9-]{5,20}$");
    private static final Pattern NOMBRE = Pattern.compile("^[\\p{L}][\\p{L} .'-]*$");

    private Validaciones() {
    }

    /** Nombre o apellido: obligatorio, solo letras, espacios, punto, apóstrofo o guion. */
    public static String nombre(String valor, String campo) {
        if (valor == null || valor.isBlank()) return "El " + campo + " es obligatorio";
        String v = valor.strip();
        if (v.length() < 2) return "El " + campo + " debe tener al menos 2 letras";
        if (v.length() > 100) return "El " + campo + " es demasiado largo";
        if (!NOMBRE.matcher(v).matches()) return "El " + campo + " solo puede tener letras";
        return null;
    }

    /** Correo: opcional, pero si se escribe debe tener formato usuario@dominio.com */
    public static String correo(String valor) {
        if (valor == null || valor.isBlank()) return null;
        String v = valor.strip();
        if (v.length() > 150) return "El correo es demasiado largo";
        if (!CORREO.matcher(v).matches()) return "Correo inválido (ej. nombre@correo.com)";
        return null;
    }

    /** Teléfono: opcional, de 8 a 15 dígitos; se permiten espacios, guiones, paréntesis y "+". */
    public static String telefono(String valor) {
        if (valor == null || valor.isBlank()) return null;
        String v = valor.strip();
        if (!TELEFONO.matcher(v).matches()) return "El teléfono solo puede tener números, espacios y guiones";
        long digitos = v.chars().filter(Character::isDigit).count();
        if (digitos < 8 || digitos > 15) return "El teléfono debe tener entre 8 y 15 dígitos";
        if (v.length() > 20) return "El teléfono es demasiado largo";
        return null;
    }

    /** Documento: obligatorio. Cédula (001-010190-0001A) o pasaporte de 5 a 20 caracteres. */
    public static String documento(String valor) {
        if (valor == null || valor.isBlank()) return "El documento es obligatorio";
        String v = valor.strip();
        if (CEDULA.matcher(v).matches()) return null;
        if (v.matches("^\\d{3}-?\\d{6}-?\\d{4}$")) return "A la cédula le falta la letra final (ej. 001-010190-0001A)";
        if (!DOCUMENTO.matcher(v).matches()) return "Documento inválido: use la cédula (001-010190-0001A) o un pasaporte de 5 a 20 letras y números";
        return null;
    }
}
