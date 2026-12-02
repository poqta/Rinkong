package ni.edu.uam.rinkong.componentes;

import java.time.LocalTime;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convierte lo que el usuario escribe en un campo de hora en un LocalTime.
 * Acepta "8", "8:30", "0830", "830", "8.30", "2:15 pm", "12 am".
 */
public final class Horas {

    private static final Pattern PATRON =
            Pattern.compile("^(\\d{1,2})(?:[:.h ]?(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?$");

    private Horas() {
    }

    /** Devuelve la hora escrita, o null si el texto no es una hora válida. */
    public static LocalTime interpretar(String texto) {
        if (texto == null) return null;
        Matcher m = PATRON.matcher(texto.trim().toLowerCase(Locale.ROOT));
        if (!m.matches()) return null;

        String digitos = m.group(1);
        if (m.group(2) == null && digitos.length() > 2) {
            return null;
        }
        int horas = Integer.parseInt(digitos);
        int minutos = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));

        String sufijo = m.group(3);
        if (sufijo != null) {
            if (horas < 1 || horas > 12) return null;
            boolean pm = sufijo.startsWith("p");
            horas = horas % 12 + (pm ? 12 : 0);
        }
        if (horas > 23 || minutos > 59) return null;
        return LocalTime.of(horas, minutos);
    }
}
