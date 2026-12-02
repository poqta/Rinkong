package ni.edu.uam.rinkong.componentes;

import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.function.Function;

/**
 * Muestra el error de un campo justo debajo de él (en lugar de una alerta).
 *
 * El error aparece al salir del campo con un valor inválido y, desde ese momento,
 * se actualiza mientras se escribe, para que el usuario vea cuándo ya quedó bien.
 */
public final class ValidacionCampo {

    private final TextField campo;
    private final Label error;
    private final Function<String, String> regla;
    private boolean mostrando;

    private ValidacionCampo(TextField campo, Label error, Function<String, String> regla) {
        this.campo = campo;
        this.error = error;
        this.regla = regla;
        ocultar();

        campo.focusedProperty().addListener((obs, antes, enfocado) -> {
            if (!enfocado && !campo.getText().isBlank()) validar();
        });
        campo.textProperty().addListener((obs, antes, ahora) -> {
            if (mostrando) validar();
        });
    }

    /**
     * @param regla devuelve el mensaje de error, o null si el valor es válido
     */
    public static ValidacionCampo de(TextField campo, Label error, Function<String, String> regla) {
        return new ValidacionCampo(campo, error, regla);
    }

    /** Valida el campo, muestra u oculta el mensaje y devuelve true si es válido. */
    public boolean validar() {
        String mensaje = regla.apply(campo.getText());
        if (mensaje == null) {
            ocultar();
            return true;
        }
        error.setText(mensaje);
        error.setVisible(true);
        error.setManaged(true);
        if (!campo.getStyleClass().contains("campo-invalido")) campo.getStyleClass().add("campo-invalido");
        mostrando = true;
        return false;
    }

    /** Quita el mensaje (por ejemplo, al limpiar el formulario). */
    public void ocultar() {
        error.setVisible(false);
        error.setManaged(false);
        campo.getStyleClass().remove("campo-invalido");
        mostrando = false;
    }

    /** Valida todos los campos; enfoca el primero con error. Devuelve true si todos son válidos. */
    public static boolean validarTodos(List<ValidacionCampo> campos) {
        boolean todos = true;
        for (ValidacionCampo v : campos) {
            if (!v.validar() && todos) {
                v.campo.requestFocus();
                todos = false;
            }
        }
        return todos;
    }
}
