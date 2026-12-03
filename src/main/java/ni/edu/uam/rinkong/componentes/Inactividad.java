package ni.edu.uam.rinkong.componentes;

import javafx.animation.PauseTransition;
import javafx.collections.ListChangeListener;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.InputEvent;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Cierra la sesión si nadie usa la aplicación durante un tiempo.
 *
 * Cualquier movimiento del mouse, clic, tecla o desplazamiento (en cualquier ventana
 * de la aplicación) reinicia la cuenta. Un minuto antes avisa con una notificación.
 */
public final class Inactividad {

    private final PauseTransition limite;
    private final PauseTransition aviso;
    private final EventHandler<InputEvent> reiniciar = e -> reiniciar();
    private final ListChangeListener<Window> nuevasVentanas = cambio -> {
        while (cambio.next()) {
            for (Window w : cambio.getAddedSubList()) escuchar(w.getScene());
        }
    };
    private boolean activa = true;

    private Inactividad(Node referencia, Duration tiempo, Runnable alExpirar) {
        limite = new PauseTransition(tiempo);
        limite.setOnFinished(e -> {
            if (activa) {
                detener();
                alExpirar.run();
            }
        });

        // Aviso un minuto antes (o a la mitad si el tiempo es menor a 2 minutos)
        Duration antes = tiempo.greaterThan(Duration.minutes(2)) ? tiempo.subtract(Duration.minutes(1)) : tiempo.divide(2);
        aviso = new PauseTransition(antes);
        aviso.setOnFinished(e -> Notificacion.error(referencia,
                "Por inactividad, la sesión se cerrará en " + segundos(tiempo.subtract(antes)) + ". Mueva el mouse para continuar."));

        // La escena principal puede no estar todavía en una ventana: se escucha directamente
        escuchar(referencia.getScene());
        Window.getWindows().forEach(w -> escuchar(w.getScene()));
        Window.getWindows().addListener(nuevasVentanas);
        reiniciar();
    }

    /**
     * Empieza a vigilar la inactividad.
     *
     * @param referencia nodo de la ventana principal (para mostrar el aviso)
     * @param tiempo     tiempo sin uso tras el cual se cierra la sesión
     * @param alExpirar  qué hacer cuando se cumple el tiempo
     */
    public static Inactividad vigilar(Node referencia, Duration tiempo, Runnable alExpirar) {
        return new Inactividad(referencia, tiempo, alExpirar);
    }

    /** Deja de vigilar (al cerrar la sesión). Los filtros que quedan ya no hacen nada. */
    public void detener() {
        activa = false;
        limite.stop();
        aviso.stop();
        Window.getWindows().removeListener(nuevasVentanas);
    }

    private void reiniciar() {
        if (!activa) return;
        limite.playFromStart();
        aviso.playFromStart();
    }

    private void escuchar(Scene escena) {
        if (escena == null) return;
        escena.addEventFilter(MouseEvent.MOUSE_MOVED, reiniciar::handle);
        escena.addEventFilter(MouseEvent.MOUSE_PRESSED, reiniciar::handle);
        escena.addEventFilter(KeyEvent.KEY_PRESSED, reiniciar::handle);
        escena.addEventFilter(ScrollEvent.SCROLL, reiniciar::handle);
    }

    private static String segundos(Duration d) {
        long s = Math.round(d.toSeconds());
        return s >= 60 ? (s / 60) + " minuto(s)" : s + " segundos";
    }
}
