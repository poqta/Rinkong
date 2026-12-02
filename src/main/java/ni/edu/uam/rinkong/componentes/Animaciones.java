package ni.edu.uam.rinkong.componentes;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * Animaciones cortas y discretas que hacen la interfaz más fluida.
 */
public final class Animaciones {

    private Animaciones() {
    }

    /** Hace aparecer un contenido con un leve desvanecido y desplazamiento hacia arriba. */
    public static void aparecer(Node nodo) {
        nodo.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(220), nodo);
        fade.setToValue(1);
        TranslateTransition subir = new TranslateTransition(Duration.millis(220), nodo);
        subir.setFromY(10);
        subir.setToY(0);
        subir.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(fade, subir).play();
    }

    /** El nodo crece un poco al pasar el mouse (tarjetas y mosaicos clicables). */
    public static void crecerAlPasar(Node nodo) {
        ScaleTransition entrar = new ScaleTransition(Duration.millis(120), nodo);
        entrar.setToX(1.03);
        entrar.setToY(1.03);
        ScaleTransition salir = new ScaleTransition(Duration.millis(120), nodo);
        salir.setToX(1);
        salir.setToY(1);
        nodo.setOnMouseEntered(e -> {
            salir.stop();
            entrar.playFromStart();
        });
        nodo.setOnMouseExited(e -> {
            entrar.stop();
            salir.playFromStart();
        });
    }
}
