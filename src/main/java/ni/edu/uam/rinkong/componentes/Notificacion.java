package ni.edu.uam.rinkong.componentes;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Avisos breves ("toast") que aparecen en la esquina inferior derecha de la ventana
 * y desaparecen solos. Sirven para confirmar acciones sin interrumpir al usuario.
 */
public final class Notificacion {

    private static Popup actual;

    private Notificacion() {
    }

    /** Aviso de éxito (ej. "Reserva guardada correctamente"). */
    public static void exito(Node referencia, String mensaje) {
        mostrar(referencia, mensaje, "toast-exito");
    }

    /** Aviso de error que no requiere detener al usuario. */
    public static void error(Node referencia, String mensaje) {
        mostrar(referencia, mensaje, "toast-error");
    }

    private static void mostrar(Node referencia, String mensaje, String estilo) {
        if (referencia == null || referencia.getScene() == null) return;
        Window ventana = referencia.getScene().getWindow();
        if (ventana == null || !ventana.isShowing()) return;

        if (actual != null) {
            actual.hide();
        }

        Region marca = new Region();
        marca.getStyleClass().add("toast-marca");
        Label texto = new Label(mensaje);
        texto.getStyleClass().add("toast-texto");
        texto.setWrapText(true);
        texto.setMaxWidth(360);

        HBox caja = new HBox(marca, texto);
        caja.getStyleClass().addAll("toast", estilo);
        // El Popup tiene su propia escena: se le pasan las mismas hojas de estilo
        caja.getStylesheets().setAll(referencia.getScene().getStylesheets());

        Popup popup = new Popup();
        popup.getContent().add(caja);
        popup.setAutoHide(false);
        popup.setHideOnEscape(true);
        actual = popup;

        caja.setOpacity(0);
        popup.show(ventana);
        caja.applyCss();
        caja.layout();
        double ancho = caja.prefWidth(-1);
        double alto = caja.prefHeight(ancho);
        popup.setX(ventana.getX() + ventana.getWidth() - ancho - 28);
        popup.setY(ventana.getY() + ventana.getHeight() - alto - 28);

        FadeTransition entrar = new FadeTransition(Duration.millis(180), caja);
        entrar.setToValue(1);
        TranslateTransition subir = new TranslateTransition(Duration.millis(180), caja);
        subir.setFromY(12);
        subir.setToY(0);
        PauseTransition esperar = new PauseTransition(Duration.seconds(2.8));
        FadeTransition salir = new FadeTransition(Duration.millis(250), caja);
        salir.setToValue(0);

        SequentialTransition animacion = new SequentialTransition(new ParallelTransition(entrar, subir), esperar, salir);
        animacion.setOnFinished(e -> {
            popup.hide();
            if (actual == popup) actual = null;
        });
        caja.setOnMouseClicked(e -> animacion.jumpTo(animacion.getTotalDuration()));
        animacion.play();
    }
}
