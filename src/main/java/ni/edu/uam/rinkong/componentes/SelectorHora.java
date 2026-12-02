package ni.edu.uam.rinkong.componentes;

import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.util.StringConverter;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Componente para seleccionar una HORA (JavaFX no trae uno propio).
 *
 * Es un Spinner de LocalTime en formato 24 h (HH:mm):
 * - Las flechas (o las teclas ↑ ↓) suben o bajan la hora de 15 en 15 minutos.
 * - También se puede escribir: "8", "8:30", "0830", "8.30", "2:15 pm".
 * - Si se escribe algo inválido, se conserva la hora anterior.
 *
 * Se puede usar desde FXML: {@code <SelectorHora fx:id="horaDesde" />}
 */
public class SelectorHora extends Spinner<LocalTime> {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern PATRON =
            Pattern.compile("^(\\d{1,2})(?:[:.h ]?(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?$");

    public SelectorHora() {
        this(LocalTime.MIDNIGHT, 15);
    }

    public SelectorHora(LocalTime inicial, int pasoMinutos) {
        SpinnerValueFactory<LocalTime> fabrica = new SpinnerValueFactory<>() {
            @Override
            public void decrement(int pasos) {
                setValue(actual().minusMinutes((long) pasos * pasoMinutos));
            }

            @Override
            public void increment(int pasos) {
                setValue(actual().plusMinutes((long) pasos * pasoMinutos));
            }

            private LocalTime actual() {
                return getValue() == null ? LocalTime.MIDNIGHT : getValue();
            }
        };
        fabrica.setWrapAround(true);
        fabrica.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalTime hora) {
                return hora == null ? "" : FORMATO.format(hora);
            }

            @Override
            public LocalTime fromString(String texto) {
                LocalTime leida = interpretar(texto);
                return leida != null ? leida : getValue();
            }
        });
        fabrica.setValue(inicial);

        setValueFactory(fabrica);
        setEditable(true);
        setPrefWidth(105);
        getStyleClass().add("selector-hora");

        // Confirma lo escrito al salir del campo
        getEditor().focusedProperty().addListener((obs, antes, enfocado) -> {
            if (!enfocado) {
                confirmarTexto();
            }
        });
        getEditor().setOnAction(e -> confirmarTexto());
    }

    public LocalTime getHora() {
        return getValue();
    }

    public void setHora(LocalTime hora) {
        getValueFactory().setValue(hora);
    }

    // Lee el texto escrito y lo vuelve a mostrar con el formato HH:mm
    private void confirmarTexto() {
        LocalTime leida = interpretar(getEditor().getText());
        if (leida != null) {
            getValueFactory().setValue(leida);
        }
        getEditor().setText(FORMATO.format(getValue()));
    }

    /** Convierte texto como "8", "8:30", "0830" o "2:15 pm" en una hora; null si no es válido. */
    static LocalTime interpretar(String texto) {
        if (texto == null) return null;
        Matcher m = PATRON.matcher(texto.trim().toLowerCase());
        if (!m.matches()) return null;

        int horas;
        int minutos;
        String digitos = m.group(1);
        if (m.group(2) == null && digitos.length() > 2) {
            return null;
        }
        horas = Integer.parseInt(digitos);
        minutos = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));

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
