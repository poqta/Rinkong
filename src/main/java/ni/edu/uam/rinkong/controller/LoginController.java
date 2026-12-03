package ni.edu.uam.rinkong.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import ni.edu.uam.rinkong.PrincipalApplication;
import ni.edu.uam.rinkong.model.Usuario;
import ni.edu.uam.rinkong.seguridad.Sesion;
import ni.edu.uam.rinkong.service.UsuarioService;

/**
 * Pantalla de inicio de sesión.
 * - Verifica usuario y contraseña contra la tabla hotel.usuario (contraseña cifrada).
 * - Tras 5 intentos fallidos bloquea el formulario 30 segundos.
 */
public class LoginController {

    private static final int MAX_INTENTOS = 5;
    private static final int SEGUNDOS_BLOQUEO = 30;

    @FXML
    private VBox tarjeta;
    @FXML
    private Label lblHotel;
    @FXML
    private TextField txtUsuario;
    @FXML
    private PasswordField txtContrasena;
    @FXML
    private TextField txtContrasenaVisible;
    @FXML
    private CheckBox chkMostrar;
    @FXML
    private Label lblMayusculas;
    @FXML
    private Label lblError;
    @FXML
    private Button btnIngresar;

    private final UsuarioService usuarioService = new UsuarioService();
    private int intentosFallidos = 0;

    @FXML
    public void initialize() {
        // Nombre del hotel configurado (si la base todavía no responde, queda "Rinkong")
        try {
            lblHotel.setText(ni.edu.uam.rinkong.service.ConfiguracionService.actual().getNombreHotel());
        } catch (RuntimeException ignorada) {
            // Se deja el nombre por defecto
        }

        // "Mostrar contraseña": el campo de texto visible comparte el texto con el PasswordField
        txtContrasenaVisible.textProperty().bindBidirectional(txtContrasena.textProperty());
        chkMostrar.selectedProperty().addListener((obs, antes, mostrar) -> {
            txtContrasenaVisible.setVisible(mostrar);
            txtContrasena.setVisible(!mostrar);
            (mostrar ? txtContrasenaVisible : txtContrasena).requestFocus();
            (mostrar ? txtContrasenaVisible : txtContrasena).end();
        });

        // Aviso de Bloq Mayús al escribir la contraseña
        txtContrasena.addEventHandler(KeyEvent.KEY_PRESSED, this::revisarMayusculas);
        txtContrasenaVisible.addEventHandler(KeyEvent.KEY_PRESSED, this::revisarMayusculas);

        // Al escribir de nuevo se oculta el error
        txtUsuario.textProperty().addListener((o, a, b) -> ocultarError());
        txtContrasena.textProperty().addListener((o, a, b) -> ocultarError());

        Platform.runLater(() -> txtUsuario.requestFocus());
    }

    /** Valida las credenciales en segundo plano (el cifrado tarda unos milisegundos). */
    @FXML
    public void Ingresar() {
        String usuario = txtUsuario.getText();
        String contrasena = txtContrasena.getText();

        Task<Usuario> tarea = new Task<>() {
            @Override
            protected Usuario call() {
                return usuarioService.autenticar(usuario, contrasena);
            }
        };
        tarea.setOnRunning(e -> {
            btnIngresar.setDisable(true);
            btnIngresar.setText("Verificando...");
        });
        tarea.setOnSucceeded(e -> {
            Sesion.iniciar(tarea.getValue());
            Stage ventana = (Stage) tarjeta.getScene().getWindow();
            PrincipalApplication.mostrarPrincipal(ventana);
        });
        tarea.setOnFailed(e -> {
            btnIngresar.setDisable(false);
            btnIngresar.setText("Iniciar sesión");
            Throwable error = tarea.getException();
            boolean credenciales = error instanceof IllegalArgumentException;
            if (credenciales) {
                intentosFallidos++;
            }
            String mensaje = credenciales ? error.getMessage()
                    : "No se pudo conectar con la base de datos. Verifique que PostgreSQL esté encendido.";
            if (intentosFallidos >= MAX_INTENTOS) {
                bloquear();
            } else {
                if (credenciales && intentosFallidos >= 3) {
                    mensaje += " (" + (MAX_INTENTOS - intentosFallidos) + " intento(s) restantes)";
                }
                mostrarError(mensaje);
            }
            sacudir();
            txtContrasena.clear();
            txtContrasena.requestFocus();
        });

        Thread hilo = new Thread(tarea, "inicio-sesion");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Bloquea el formulario unos segundos tras varios intentos fallidos
    private void bloquear() {
        btnIngresar.setDisable(true);
        txtUsuario.setDisable(true);
        txtContrasena.setDisable(true);
        txtContrasenaVisible.setDisable(true);

        int[] restantes = {SEGUNDOS_BLOQUEO};
        mostrarError("Demasiados intentos fallidos. Espere " + restantes[0] + " s.");
        Timeline cuenta = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            restantes[0]--;
            mostrarError("Demasiados intentos fallidos. Espere " + restantes[0] + " s.");
        }));
        cuenta.setCycleCount(SEGUNDOS_BLOQUEO);
        cuenta.setOnFinished(e -> {
            intentosFallidos = 0;
            btnIngresar.setDisable(false);
            txtUsuario.setDisable(false);
            txtContrasena.setDisable(false);
            txtContrasenaVisible.setDisable(false);
            ocultarError();
            txtContrasena.requestFocus();
        });
        cuenta.play();
    }

    private void revisarMayusculas(KeyEvent evento) {
        if (evento.getCode() == KeyCode.CAPS) {
            lblMayusculas.setVisible(!lblMayusculas.isVisible());
            return;
        }
        String caracter = evento.getText();
        if (caracter != null && caracter.length() == 1 && Character.isLetter(caracter.charAt(0))) {
            lblMayusculas.setVisible(Character.isUpperCase(caracter.charAt(0)) != evento.isShiftDown());
        }
    }

    private void mostrarError(String mensaje) {
        lblError.setText(mensaje);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }

    private void ocultarError() {
        if (!btnIngresar.isDisabled() || intentosFallidos < MAX_INTENTOS) {
            lblError.setVisible(false);
            lblError.setManaged(false);
        }
    }

    // Pequeña sacudida de la tarjeta cuando el acceso falla
    private void sacudir() {
        TranslateTransition t = new TranslateTransition(Duration.millis(55), tarjeta);
        t.setFromX(0);
        t.setByX(9);
        t.setCycleCount(6);
        t.setAutoReverse(true);
        t.setOnFinished(e -> tarjeta.setTranslateX(0));
        t.play();
    }
}
