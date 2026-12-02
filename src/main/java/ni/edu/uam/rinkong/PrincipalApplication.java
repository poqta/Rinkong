package ni.edu.uam.rinkong;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ni.edu.uam.rinkong.componentes.Tema;
import ni.edu.uam.rinkong.database.JPAUtil;

import java.io.IOException;

public class PrincipalApplication extends Application {

    @Override
    public void start(Stage stage) {

        // Aplica el tema (claro u oscuro) a todas las ventanas que se abran
        Tema.iniciar();

        // Pantalla de bienvenida animada
        SplashScreen splash = new SplashScreen();
        splash.mostrar(() -> abrirPrincipal(stage));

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

    // Abre la ventana principal cuando termina la animación
    private void abrirPrincipal(Stage stage) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(
                    PrincipalApplication.class.getResource("principal-view.fxml")
            );
            // Tamaño inicial: hasta 1440 x 900, sin pasarse del 94 % de la pantalla
            Rectangle2D pantalla = Screen.getPrimary().getVisualBounds();
            double ancho = Math.min(1440, pantalla.getWidth() * 0.94);
            double alto = Math.min(900, pantalla.getHeight() * 0.94);
            Scene scene = new Scene(fxmlLoader.load(), ancho, alto);

            stage.setTitle("Rinkong - Administración Hotelera");
            stage.setScene(scene);
            stage.setResizable(true);
            stage.setMinWidth(Math.min(1100, pantalla.getWidth()));
            stage.setMinHeight(Math.min(680, pantalla.getHeight()));
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}