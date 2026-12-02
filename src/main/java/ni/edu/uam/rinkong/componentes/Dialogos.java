package ni.edu.uam.rinkong.componentes;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

import java.util.Optional;

/**
 * Diálogos de confirmación para acciones que no se pueden deshacer
 * (eliminar, cancelar una reserva, hacer check-out).
 */
public final class Dialogos {

    private Dialogos() {
    }

    /**
     * Pregunta al usuario antes de continuar.
     *
     * @param referencia    nodo de la ventana desde la que se pregunta
     * @param titulo        pregunta principal (ej. "¿Eliminar este huésped?")
     * @param detalle       explicación de lo que va a pasar
     * @param textoAceptar  texto del botón que confirma (ej. "Eliminar")
     * @param peligro       true pinta el botón de rojo (acción destructiva)
     * @return true si el usuario confirmó
     */
    public static boolean confirmar(Node referencia, String titulo, String detalle,
                                    String textoAceptar, boolean peligro) {
        ButtonType aceptar = new ButtonType(textoAceptar, ButtonBar.ButtonData.OK_DONE);
        ButtonType volver = new ButtonType("Volver", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert alerta = new Alert(Alert.AlertType.NONE, detalle, aceptar, volver);
        alerta.setTitle("Confirmar");
        alerta.setHeaderText(titulo);
        if (peligro) {
            alerta.getDialogPane().getStyleClass().add("peligro");
        }
        if (referencia != null && referencia.getScene() != null) {
            alerta.initOwner(referencia.getScene().getWindow());
        }

        Optional<ButtonType> respuesta = alerta.showAndWait();
        return respuesta.isPresent() && respuesta.get() == aceptar;
    }
}
