package ni.edu.uam.rinkong;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ni.edu.uam.rinkong.database.JPAUtil;

import java.io.IOException;

public class PrincipalApplication extends Application {

    @Override
    public void start(Stage stage) {

        // 1) Pantalla de bienvenida animada
        SplashScreen splash = new SplashScreen();
        splash.mostrar(() -> abrirPrincipal(stage));

        // 2) Mientras corre la animación, se conecta a PostgreSQL en segundo plano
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
            Scene scene = new Scene(fxmlLoader.load());

            stage.setTitle("Rinkong - Administración Hotelera");
            stage.setScene(scene);
            stage.setResizable(false);
            stage.show();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}