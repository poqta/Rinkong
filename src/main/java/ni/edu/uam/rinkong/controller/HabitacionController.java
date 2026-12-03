package ni.edu.uam.rinkong.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import ni.edu.uam.rinkong.componentes.BuscadorTabla;
import ni.edu.uam.rinkong.componentes.ComboBuscable;
import ni.edu.uam.rinkong.componentes.Dialogos;
import ni.edu.uam.rinkong.componentes.ExportadorCsv;
import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.componentes.Notificacion;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.service.HabitacionService;

import java.math.BigDecimal;
import java.util.List;

public class HabitacionController {

    @FXML
    private TextField txtNumero;
    @FXML
    private TextField txtTipo;
    @FXML
    private TextField txtPrecio;
    @FXML
    private ComboBox<String> cbEstado;
    @FXML
    private TableView<Habitacion> tablaHabitaciones;
    @FXML
    private TableColumn<Habitacion, Long> colId;
    @FXML
    private TableColumn<Habitacion, String> colNumero;
    @FXML
    private TableColumn<Habitacion, String> colTipo;
    @FXML
    private TableColumn<Habitacion, BigDecimal> colPrecio;
    @FXML
    private TableColumn<Habitacion, String> colEstado;
    @FXML
    private TableColumn<Habitacion, String> colPrecioNio;
    @FXML
    private TableColumn<Habitacion, String> colLimpieza;
    @FXML
    private Label lblPrecioNio;
    @FXML
    private Button btnGuardar;
    @FXML
    private Button btnActualizar;
    @FXML
    private Button btnEliminar;
    @FXML
    private Button btnLimpiar;
    @FXML
    private Label lblMensaje;
    @FXML
    private TextField txtBuscar;
    @FXML
    private Label lblConteo;

    // Permite utilizar los métodos de HabitacionService
    private final HabitacionService servicio = new HabitacionService();
    private final ObservableList<Habitacion> habitaciones = FXCollections.observableArrayList();
    private Habitacion seleccionada;
    // ComboBox de estado en el que se puede escribir para buscar
    private ComboBuscable<String> buscadorEstado;

    // Configura la tabla y carga las habitaciones al abrir la ventana
    @FXML
    public void initialize() {
        if (colId != null) colId.setCellValueFactory(new PropertyValueFactory<>("idHabitacion"));
        if (colNumero != null) colNumero.setCellValueFactory(new PropertyValueFactory<>("numero"));
        if (colTipo != null) colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        if (colPrecio != null) colPrecio.setCellValueFactory(new PropertyValueFactory<>("precioNoche"));
        if (colEstado != null) colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));

        // Agrega los estados disponibles al ComboBox
        if (cbEstado != null) {
            buscadorEstado = ComboBuscable.aplicar(cbEstado, estado -> estado);
            buscadorEstado.setDatos(List.of("Disponible", "Ocupada", "Mantenimiento"));
        }

        // Detecta cuando seleccionamos una habitación de la tabla
        if (tablaHabitaciones != null) {
            tablaHabitaciones.setItems(habitaciones);
            // Búsqueda rápida y estado con insignia de color
            BuscadorTabla.aplicar(tablaHabitaciones, habitaciones, txtBuscar, h ->
                    h.getNumero() + " " + h.getTipo() + " " + h.getPrecioNoche() + " " + h.getEstado(), lblConteo);
            Insignias.aplicar(colEstado);

            // Precio en córdobas y estado de limpieza
            colPrecioNio.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                    ni.edu.uam.rinkong.service.Moneda.enCordobas(d.getValue().getPrecioNoche())));
            colLimpieza.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().getEstadoLimpieza()));
            Insignias.aplicar(colLimpieza);
            txtPrecio.textProperty().addListener((o, a, texto) -> {
                try {
                    BigDecimal p = new BigDecimal(texto.strip());
                    lblPrecioNio.setText("Equivale a " + ni.edu.uam.rinkong.service.Moneda.enCordobas(p) + " por noche");
                } catch (RuntimeException e) {
                    lblPrecioNio.setText("");
                }
            });
            tablaHabitaciones.getSelectionModel().selectedItemProperty()
                    .addListener((observable, anterior, actual) -> seleccionar(actual));
        }
        cargarHabitaciones();
    }

    // Guarda una nueva habitación y actualiza la tabla
    @FXML
    public void Guardar() {
        try {
            Habitacion habitacion = leerFormulario();
            servicio.guardar(habitacion);
            limpiarFormulario();
            cargarHabitaciones();
            mostrarMensaje("Habitación guardada correctamente");
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Actualiza la habitación seleccionada conservando su ID
    @FXML
    public void Actualizar() {
        if (seleccionada == null) {
            mostrarError(new IllegalArgumentException("Seleccione una habitación"));
            return;
        }
        try {
            Habitacion habitacion = leerFormulario();
            habitacion.setIdHabitacion(seleccionada.getIdHabitacion());
            servicio.actualizar(habitacion);
            limpiarFormulario();
            cargarHabitaciones();
            mostrarMensaje("Habitación actualizada correctamente");
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Elimina la habitación seleccionada de la base de datos
    @FXML
    public void Eliminar() {
        if (seleccionada == null) {
            mostrarError(new IllegalArgumentException("Seleccione una habitación"));
            return;
        }
        if (!Dialogos.confirmar(tablaHabitaciones,
                "¿Eliminar la habitación " + seleccionada.getNumero() + "?",
                seleccionada.getTipo() + " · $" + seleccionada.getPrecioNoche() + " por noche"
                        + "\n\nEsta acción no se puede deshacer.",
                "Eliminar", true)) {
            return;
        }
        try {
            servicio.eliminar(seleccionada.getIdHabitacion());
            limpiarFormulario();
            cargarHabitaciones();
            mostrarMensaje("Habitación eliminada correctamente");
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    @FXML
    public void Limpiar() {
        limpiarFormulario();
    }

    // Consulta las habitaciones mediante el Service y actualiza la lista
    private void cargarHabitaciones() {
        try {
            habitaciones.setAll(servicio.listar());
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Obtiene los datos ingresados y crea un objeto Habitacion
    private Habitacion leerFormulario() {
        if (txtNumero == null || txtTipo == null || txtPrecio == null) {
            throw new IllegalArgumentException("Los controles del formulario no están disponibles");
        }

        // Convierte el precio a BigDecimal para manejar valores decimales
        BigDecimal precio;
        try {
            precio = new BigDecimal(txtPrecio.getText().trim().replace(',', '.'));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("El precio por noche no es válido", e);
        }

        String estado = cbEstado != null ? cbEstado.getValue() : null;
        return new Habitacion(txtNumero.getText().trim(), txtTipo.getText().trim(), precio, estado);
    }

    // Coloca en el formulario los datos de la fila seleccionada
    private void seleccionar(Habitacion habitacion) {
        seleccionada = habitacion;
        if (habitacion == null) return;
        if (txtNumero != null) txtNumero.setText(habitacion.getNumero());
        if (txtTipo != null) txtTipo.setText(habitacion.getTipo());
        if (txtPrecio != null) txtPrecio.setText(habitacion.getPrecioNoche().toPlainString());
        if (buscadorEstado != null) buscadorEstado.seleccionar(habitacion.getEstado());
    }

    // Limpia los campos y elimina la selección de la tabla
    private void limpiarFormulario() {
        seleccionada = null;
        if (tablaHabitaciones != null) tablaHabitaciones.getSelectionModel().clearSelection();
        if (txtNumero != null) txtNumero.clear();
        if (txtTipo != null) txtTipo.clear();
        if (txtPrecio != null) txtPrecio.clear();
        if (buscadorEstado != null) buscadorEstado.limpiar();
        if (lblMensaje != null) lblMensaje.setText("");
    }

    private void mostrarMensaje(String mensaje) {
        if (lblMensaje != null) lblMensaje.setText(mensaje);
        Notificacion.exito(tablaHabitaciones, mensaje);
    }

    // Muestra los errores en una alerta y en el mensaje de la ventana
    private void mostrarError(RuntimeException excepcion) {
        String mensaje = excepcion.getMessage() != null ? excepcion.getMessage() : "Ocurrió un error inesperado";
        if (lblMensaje != null) lblMensaje.setText(mensaje);

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }

    // Exporta lo que muestra la tabla a un archivo CSV para Excel
    @FXML
    public void Exportar() {
        ExportadorCsv.exportar(tablaHabitaciones, "Habitaciones");
    }
}
