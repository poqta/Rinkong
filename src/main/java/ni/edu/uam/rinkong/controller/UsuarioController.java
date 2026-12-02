package ni.edu.uam.rinkong.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import ni.edu.uam.rinkong.componentes.BuscadorTabla;
import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.componentes.Notificacion;
import ni.edu.uam.rinkong.model.Usuario;
import ni.edu.uam.rinkong.service.UsuarioService;

import java.time.format.DateTimeFormatter;

/**
 * Módulo de usuarios (solo Administrador): crear cuentas, cambiar rol,
 * activar/desactivar y restablecer contraseñas.
 */
public class UsuarioController {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private TextField txtNombre;
    @FXML
    private TextField txtUsuario;
    @FXML
    private ComboBox<String> cmbRol;
    @FXML
    private Label lblDescripcionRol;
    @FXML
    private Label lblContrasena;
    @FXML
    private PasswordField txtContrasena;
    @FXML
    private PasswordField txtConfirmar;
    @FXML
    private CheckBox chkActivo;
    @FXML
    private Button btnGuardar;
    @FXML
    private Button btnActualizar;
    @FXML
    private Label lblModo;
    @FXML
    private Label lblMensaje;
    @FXML
    private TextField txtBuscar;
    @FXML
    private Label lblConteo;
    @FXML
    private TableView<Usuario> tablaUsuarios;
    @FXML
    private TableColumn<Usuario, String> colNombre;
    @FXML
    private TableColumn<Usuario, String> colUsuario;
    @FXML
    private TableColumn<Usuario, String> colRol;
    @FXML
    private TableColumn<Usuario, String> colEstado;
    @FXML
    private TableColumn<Usuario, String> colUltimoAcceso;

    private final UsuarioService servicio = new UsuarioService();
    private final ObservableList<Usuario> usuarios = FXCollections.observableArrayList();
    private Usuario seleccionado;

    @FXML
    public void initialize() {
        colNombre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombre()));
        colUsuario.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsuario()));
        colRol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRol()));
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isActivo() ? "Activo" : "Inactivo"));
        colUltimoAcceso.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getUltimoAcceso() == null ? "Nunca" : d.getValue().getUltimoAcceso().format(FECHA_HORA)));
        Insignias.aplicar(colRol);
        Insignias.aplicar(colEstado);

        tablaUsuarios.setItems(usuarios);
        BuscadorTabla.aplicar(tablaUsuarios, usuarios, txtBuscar,
                u -> u.getNombre() + " " + u.getUsuario() + " " + u.getRol() + " " + (u.isActivo() ? "activo" : "inactivo"),
                lblConteo);
        tablaUsuarios.getSelectionModel().selectedItemProperty()
                .addListener((obs, antes, ahora) -> seleccionar(ahora));

        cmbRol.setItems(FXCollections.observableArrayList(Usuario.RECEPCIONISTA, Usuario.ADMINISTRADOR));
        cmbRol.valueProperty().addListener((obs, antes, rol) -> lblDescripcionRol.setText(
                Usuario.ADMINISTRADOR.equals(rol)
                        ? "Acceso completo a todo el sistema."
                        : "Reservas, huéspedes y ofertas."));

        limpiarFormulario();
        cargar();
    }

    @FXML
    public void Guardar() {
        try {
            verificarContrasenas(true);
            Usuario nuevo = leerFormulario();
            servicio.guardar(nuevo, txtContrasena.getText());
            limpiarFormulario();
            cargar();
            mostrarMensaje("Usuario \"" + nuevo.getUsuario() + "\" creado correctamente");
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    @FXML
    public void Actualizar() {
        if (seleccionado == null) {
            mostrarError(new IllegalArgumentException("Seleccione un usuario de la tabla"));
            return;
        }
        try {
            verificarContrasenas(false);
            Usuario cambios = leerFormulario();
            cambios.setIdUsuario(seleccionado.getIdUsuario());
            servicio.actualizar(cambios, txtContrasena.getText());
            boolean cambioContrasena = !txtContrasena.getText().isEmpty();
            limpiarFormulario();
            cargar();
            mostrarMensaje("Usuario actualizado" + (cambioContrasena ? " y contraseña restablecida" : ""));
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    @FXML
    public void Limpiar() {
        limpiarFormulario();
    }

    private void cargar() {
        try {
            usuarios.setAll(servicio.listar());
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    private Usuario leerFormulario() {
        Usuario u = new Usuario(txtUsuario.getText().strip(), txtNombre.getText().strip(), cmbRol.getValue());
        u.setActivo(chkActivo.isSelected());
        return u;
    }

    // Al crear la contraseña es obligatoria; al editar, vacía significa "no cambiarla"
    private void verificarContrasenas(boolean obligatoria) {
        String clave = txtContrasena.getText();
        if (obligatoria && clave.isEmpty()) {
            throw new IllegalArgumentException("Escriba una contraseña para el nuevo usuario");
        }
        if (!clave.equals(txtConfirmar.getText())) {
            throw new IllegalArgumentException("Las contraseñas no coinciden");
        }
    }

    private void seleccionar(Usuario u) {
        seleccionado = u;
        if (u == null) return;
        txtNombre.setText(u.getNombre());
        txtUsuario.setText(u.getUsuario());
        cmbRol.setValue(u.getRol());
        chkActivo.setSelected(u.isActivo());
        txtContrasena.clear();
        txtConfirmar.clear();
        lblModo.setText("Editando a " + u.getUsuario());
        lblContrasena.setText("NUEVA CONTRASEÑA (DEJAR VACÍO PARA NO CAMBIARLA)");
        btnGuardar.setDisable(true);
        btnActualizar.setDisable(false);
    }

    private void limpiarFormulario() {
        seleccionado = null;
        tablaUsuarios.getSelectionModel().clearSelection();
        txtNombre.clear();
        txtUsuario.clear();
        txtContrasena.clear();
        txtConfirmar.clear();
        cmbRol.setValue(Usuario.RECEPCIONISTA);
        chkActivo.setSelected(true);
        lblModo.setText("Nuevo usuario");
        lblContrasena.setText("CONTRASEÑA");
        btnGuardar.setDisable(false);
        btnActualizar.setDisable(true);
        lblMensaje.setText("");
    }

    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje);
        Notificacion.exito(tablaUsuarios, mensaje);
    }

    private void mostrarError(RuntimeException e) {
        String mensaje = e.getMessage() != null ? e.getMessage() : "Ocurrió un error inesperado";
        lblMensaje.setText(mensaje);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
