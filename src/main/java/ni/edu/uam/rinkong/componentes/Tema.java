package ni.edu.uam.rinkong.componentes;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.stage.Window;

import java.net.URL;
import java.util.prefs.Preferences;

/**
 * Administra el tema visual (claro / oscuro) de toda la aplicación.
 *
 * Escucha todas las ventanas que se abren (incluidas las alertas) y les agrega
 * la hoja de estilos base y, si corresponde, la del modo oscuro. Al cambiar el
 * modo, se actualizan al instante todas las ventanas abiertas.
 * La preferencia se recuerda entre ejecuciones (java.util.prefs).
 */
public final class Tema {

    private static final String CLAVE_PREFERENCIA = "modoOscuro";
    private static final String MARCA_REGISTRADA = "rinkong.tema.registrada";

    private static final String BASE = hoja("estilos.css");
    private static final String OSCURO = hoja("oscuro.css");

    private static final Preferences PREFERENCIAS = Preferences.userNodeForPackage(Tema.class);
    private static final BooleanProperty modoOscuro =
            new SimpleBooleanProperty(PREFERENCIAS.getBoolean(CLAVE_PREFERENCIA, false));

    private static boolean iniciado;

    private Tema() {
    }

    /** Se llama una vez al iniciar la aplicación. */
    public static synchronized void iniciar() {
        if (iniciado) return;
        iniciado = true;

        ObservableList<Window> ventanas = Window.getWindows();
        ventanas.addListener((ListChangeListener<Window>) cambio -> {
            while (cambio.next()) {
                cambio.getAddedSubList().forEach(Tema::registrar);
            }
        });
        ventanas.forEach(Tema::registrar);

        modoOscuro.addListener((obs, antes, ahora) -> {
            PREFERENCIAS.putBoolean(CLAVE_PREFERENCIA, ahora);
            Window.getWindows().forEach(v -> aplicar(v.getScene()));
        });
    }

    /** Propiedad para enlazar un botón o switch con el modo oscuro. */
    public static BooleanProperty modoOscuroProperty() {
        return modoOscuro;
    }

    public static boolean isModoOscuro() {
        return modoOscuro.get();
    }

    /** Aplica el tema actual a una escena (útil antes de mostrarla). */
    public static void aplicar(Scene escena) {
        if (escena == null) return;
        ObservableList<String> hojas = escena.getStylesheets();
        if (!hojas.contains(BASE)) {
            hojas.add(0, BASE);
        }
        if (modoOscuro.get()) {
            if (!hojas.contains(OSCURO)) hojas.add(OSCURO);
        } else {
            hojas.remove(OSCURO);
        }
    }

    // Aplica el tema a la ventana y a cualquier escena que se le asigne después
    private static void registrar(Window ventana) {
        aplicar(ventana.getScene());
        if (!ventana.getProperties().containsKey(MARCA_REGISTRADA)) {
            ventana.getProperties().put(MARCA_REGISTRADA, Boolean.TRUE);
            ventana.sceneProperty().addListener((obs, antes, escena) -> aplicar(escena));
        }
    }

    private static String hoja(String nombre) {
        URL url = Tema.class.getResource("/ni/edu/uam/rinkong/" + nombre);
        if (url == null) {
            throw new IllegalStateException("No se encontró la hoja de estilos " + nombre);
        }
        return url.toExternalForm();
    }
}
