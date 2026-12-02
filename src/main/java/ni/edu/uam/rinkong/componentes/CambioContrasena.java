package ni.edu.uam.rinkong.componentes;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import ni.edu.uam.rinkong.seguridad.Sesion;
import ni.edu.uam.rinkong.service.UsuarioService;

/**
 * Ventana para que el usuario con la sesión abierta cambie su propia contraseña.
 */
public final class CambioContrasena {

    private CambioContrasena() {
    }

    public static void mostrar(Window duenio) {
        if (!Sesion.activa()) return;

        Label miga = new Label("MI CUENTA · " + Sesion.getUsuario().getUsuario().toUpperCase());
        miga.getStyleClass().add("miga");
        Label titulo = new Label("Cambiar contraseña");
        titulo.getStyleClass().add("titulo-pagina");
        Label ayuda = new Label("Mínimo 6 caracteres. Use una que no haya usado antes.");
        ayuda.getStyleClass().add("subtitulo");

        PasswordField actual = campo("Contraseña actual");
        PasswordField nueva = campo("Nueva contraseña");
        PasswordField confirmar = campo("Repita la nueva contraseña");

        Label error = new Label();
        error.getStyleClass().add("login-error");
        error.setWrapText(true);
        error.setMaxWidth(Double.MAX_VALUE);
        error.setVisible(false);
        error.setManaged(false);

        Stage ventana = new Stage();
        Button cancelar = new Button("Cancelar");
        cancelar.getStyleClass().add("boton-secundario");
        cancelar.setCancelButton(true);
        cancelar.setOnAction(e -> ventana.close());
        Button guardar = new Button("Cambiar contraseña");
        guardar.getStyleClass().addAll("boton", "boton-primario");
        guardar.setDefaultButton(true);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox botones = new HBox(10, espacio, cancelar, guardar);
        botones.setAlignment(Pos.CENTER_RIGHT);

        guardar.setOnAction(e -> {
            String a = actual.getText(), n = nueva.getText(), c = confirmar.getText();
            // El cifrado tarda unos milisegundos: se hace en segundo plano
            Task<Void> tarea = new Task<>() {
                @Override
                protected Void call() {
                    new UsuarioService().cambiarContrasenaPropia(a, n, c);
                    return null;
                }
            };
            tarea.setOnRunning(x -> guardar.setDisable(true));
            tarea.setOnSucceeded(x -> {
                ventana.close();
                if (duenio != null && duenio.getScene() != null) {
                    Notificacion.exito(duenio.getScene().getRoot(), "Su contraseña se cambió correctamente");
                }
            });
            tarea.setOnFailed(x -> {
                guardar.setDisable(false);
                Throwable t = tarea.getException();
                error.setText(t instanceof IllegalArgumentException ? t.getMessage()
                        : "No se pudo cambiar la contraseña: " + t.getMessage());
                error.setVisible(true);
                error.setManaged(true);
            });
            Thread hilo = new Thread(tarea, "cambio-contrasena");
            hilo.setDaemon(true);
            hilo.start();
        });

        VBox tarjeta = new VBox(8, miga, titulo, ayuda, new Region() {{ setPrefHeight(6); }},
                etiqueta("CONTRASEÑA ACTUAL"), actual,
                etiqueta("NUEVA CONTRASEÑA"), nueva,
                etiqueta("CONFIRMAR NUEVA CONTRASEÑA"), confirmar,
                error, new Region() {{ setPrefHeight(6); }}, botones);
        tarjeta.getStyleClass().addAll("tarjeta", "login-tarjeta");

        VBox raiz = new VBox(tarjeta);
        raiz.setPadding(new Insets(18));
        raiz.getStyleClass().add("modulo");

        ventana.setTitle("Cambiar contraseña");
        if (duenio != null) {
            ventana.initOwner(duenio);
            ventana.initModality(Modality.WINDOW_MODAL);
        }
        ventana.setResizable(false);
        ventana.setScene(new Scene(raiz, 440, -1));
        ventana.show();
        actual.requestFocus();
    }

    private static PasswordField campo(String texto) {
        PasswordField p = new PasswordField();
        p.setPromptText(texto);
        p.getStyleClass().add("campo");
        return p;
    }

    private static Label etiqueta(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("etiqueta-campo");
        return l;
    }
}
