package ni.edu.uam.rinkong;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;
import ni.edu.uam.rinkong.componentes.Animaciones;
import ni.edu.uam.rinkong.componentes.Tema;
import ni.edu.uam.rinkong.database.JPAUtil;
import ni.edu.uam.rinkong.seguridad.Sesion;

import java.io.IOException;

/**
 * Arranque de Rinkong: pantalla de bienvenida -> inicio de sesión -> ventana principal.
 */
public class PrincipalApplication extends Application {

    @Override
    public void start(Stage stage) {

        // Aplica el tema (claro u oscuro) a todas las ventanas que se abran
        Tema.iniciar();

        // Pantalla de bienvenida animada; al terminar se pide iniciar sesión
        SplashScreen splash = new SplashScreen();
        splash.mostrar(() -> mostrarLogin(stage));

        // Mientras corre la animación, se conecta a PostgreSQL en segundo plano
        Task<Void> conexion = new Task<>() {
            @Override
            protected Void call() {
                JPAUtil.iniciar();
                return null;
            }
        };
        conexion.setOnSucceeded(e -> splash.cargaLista("Base de datos conectada"));
        conexion.setOnFailed(e -> splash.cargaLista("No se pudo conectar a la base de datos"));

        Thread hilo = new Thread(conexion, "conexion-bd");
        hilo.setDaemon(true);
        hilo.start();
    }

    /** Muestra la pantalla de inicio de sesión (también se usa al cerrar sesión). */
    public static void mostrarLogin(Stage stage) {
        Sesion.cerrar();
        try {
            FXMLLoader loader = new FXMLLoader(PrincipalApplication.class.getResource("login-view.fxml"));
            Scene escena = new Scene(loader.load());

            stage.setMinWidth(0);
            stage.setMinHeight(0);
            stage.setMaximized(false);
            stage.setTitle("Rinkong - Iniciar sesión");
            stage.setScene(escena);
            stage.sizeToScene();
            stage.setResizable(false);
            stage.centerOnScreen();
            stage.show();
            Animaciones.aparecer(escena.getRoot());
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo abrir la pantalla de inicio de sesión", e);
        }
    }

    /** Abre la ventana principal después de iniciar sesión. */
    public static void mostrarPrincipal(Stage stage) {
        try {
            FXMLLoader loader = new FXMLLoader(PrincipalApplication.class.getResource("principal-view.fxml"));
            // Tamaño inicial: hasta 1440 x 900, sin pasarse del 94 % de la pantalla
            Rectangle2D pantalla = Screen.getPrimary().getVisualBounds();
            double ancho = Math.min(1440, pantalla.getWidth() * 0.94);
            double alto = Math.min(900, pantalla.getHeight() * 0.94);
            Scene escena = new Scene(loader.load(), ancho, alto);

            stage.setTitle("Rinkong - Administración Hotelera");
            stage.setScene(escena);
            stage.setResizable(true);
            stage.sizeToScene();
            stage.setMinWidth(Math.min(1100, pantalla.getWidth()));
            stage.setMinHeight(Math.min(680, pantalla.getHeight()));
            stage.centerOnScreen();
            stage.show();
            Animaciones.aparecer(escena.getRoot());
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo abrir la ventana principal", e);
        }
    }
}
