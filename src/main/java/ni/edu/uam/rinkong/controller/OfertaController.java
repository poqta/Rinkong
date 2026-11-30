package ni.edu.uam.rinkong.controller;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.StringConverter;

import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.servicioweb.Oferta;
import ni.edu.uam.rinkong.servicioweb.OfertaService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Ventana de ofertas.
 * - Las habitaciones se leen de PostgreSQL (Hibernate).
 * - Las ofertas se crean (POST) y se listan (GET) en Supabase, por el servicio web.
 */
public class OfertaController {

    // Formato utilizado para mostrar las fechas en la tabla
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    private ComboBox<Habitacion> cmbHabitacion;
    @FXML
    private TextField txtTitulo;
    @FXML
    private TextField txtDescuento;
    @FXML
    private DatePicker dpDesde;
    @FXML
    private DatePicker dpHasta;
    @FXML
    private Label lblPrecio;
    @FXML
    private Button btnGuardar;
    @FXML
    private TableView<Oferta> tablaOfertas;
    @FXML
    private TableColumn<Oferta, String> colHabitacion;
    @FXML
    private TableColumn<Oferta, String> colTitulo;
    @FXML
    private TableColumn<Oferta, String> colDescuento;
    @FXML
    private TableColumn<Oferta, String> colDesde;
    @FXML
    private TableColumn<Oferta, String> colHasta;
    @FXML
    private Button btnRecargar;
    @FXML
    private Label lblMensaje;

    // Permiten utilizar los métodos de habitaciones y del servicio web de ofertas
    private final HabitacionService habitacionService = new HabitacionService();
    private OfertaService ofertaService;

    private final ObservableList<Oferta> ofertas = FXCollections.observableArrayList();

    // Configura la tabla, los controles y carga los datos al abrir la ventana
    @FXML
    public void initialize() {
        colHabitacion.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().habitacionNumero()));
        colTitulo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().titulo()));
        colDescuento.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().descuento() + " %"));
        colDesde.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().vigenteDesde().format(FECHA)));
        colHasta.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().vigenteHasta().format(FECHA)));
        tablaOfertas.setItems(ofertas);

        // Define cómo se muestra cada habitación dentro del ComboBox
        cmbHabitacion.setConverter(new StringConverter<>() {
            @Override
            public String toString(Habitacion h) {
                return h == null ? "" : h.getNumero() + " - " + h.getTipo() + "  ($" + h.getPrecioNoche() + ")";
            }

            @Override
            public Habitacion fromString(String texto) {
                return null;
            }
        });

        // Vista previa del precio con descuento
        cmbHabitacion.valueProperty().addListener((obs, a, b) -> actualizarPrecio());
        txtDescuento.textProperty().addListener((obs, a, b) -> actualizarPrecio());

        dpDesde.setValue(LocalDate.now());
        dpHasta.setValue(LocalDate.now().plusDays(7));

        // Habitaciones: vienen de PostgreSQL
        try {
            cmbHabitacion.setItems(FXCollections.observableArrayList(habitacionService.listar()));
        } catch (RuntimeException e) {
            mostrarError("No se pudieron cargar las habitaciones: " + e.getMessage());
        }

        // Ofertas: vienen de Supabase
        try {
            ofertaService = new OfertaService();
            Recargar();
        } catch (RuntimeException e) {
            btnGuardar.setDisable(true);
            btnRecargar.setDisable(true);
            mostrarError(e.getMessage());
        }
    }

    /** GET a Supabase: vuelve a traer la lista de ofertas. */
    @FXML
    public void Recargar() {

        // Task permite consultar el servicio web sin detener la interfaz
        Task<List<Oferta>> tarea = new Task<>() {
            @Override
            protected List<Oferta> call() {
                return ofertaService.listar();
            }
        };

        tarea.setOnRunning(e -> lblMensaje.setText("Consultando ofertas en Supabase..."));

        // Actualiza la tabla cuando termina la consulta
        tarea.setOnSucceeded(e -> {
            ofertas.setAll(tarea.getValue());
            lblMensaje.setText(ofertas.size() + " oferta(s) activas en Supabase");
        });

        tarea.setOnFailed(e -> lblMensaje.setText(mensaje(tarea.getException())));
        ejecutar(tarea);
    }

    /** POST a Supabase: envía la oferta nueva. */
    @FXML
    public void Guardar() {
        Oferta nueva;
        try {
            nueva = leerFormulario();
        } catch (RuntimeException e) {
            mostrarError(e.getMessage());
            return;
        }

        // Envía la oferta al servicio web mediante una tarea
        Task<Oferta> tarea = new Task<>() {
            @Override
            protected Oferta call() {
                return ofertaService.crear(nueva);
            }
        };

        tarea.setOnRunning(e -> {
            btnGuardar.setDisable(true);
            lblMensaje.setText("Enviando oferta a Supabase...");
        });

        // Si se guarda correctamente, limpia los campos y recarga las ofertas
        tarea.setOnSucceeded(e -> {
            btnGuardar.setDisable(false);
            Limpiar();
            lblMensaje.setText("Oferta \"" + tarea.getValue().titulo() + "\" guardada en Supabase");
            Recargar();
        });

        tarea.setOnFailed(e -> {
            btnGuardar.setDisable(false);
            mostrarError(mensaje(tarea.getException()));
        });
        ejecutar(tarea);
    }

    // Limpia los campos y restablece las fechas del formulario
    @FXML
    public void Limpiar() {
        cmbHabitacion.getSelectionModel().clearSelection();
        cmbHabitacion.setValue(null);
        txtTitulo.clear();
        txtDescuento.clear();
        dpDesde.setValue(LocalDate.now());
        dpHasta.setValue(LocalDate.now().plusDays(7));
        lblPrecio.setText("");
    }

    // Obtiene los datos del formulario para crear una nueva oferta
    private Oferta leerFormulario() {
        Habitacion habitacion = cmbHabitacion.getValue();
        if (habitacion == null) {
            throw new IllegalArgumentException("Seleccione una habitación");
        }

        int descuento;
        try {
            descuento = Integer.parseInt(txtDescuento.getText().trim().replace("%", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El descuento debe ser un número entero (ej. 20)");
        }

        // La validación completa (título, rango 1-90, fechas) la hace OfertaService
        return new Oferta(habitacion.getNumero(), txtTitulo.getText(), descuento,
                dpDesde.getValue(), dpHasta.getValue());
    }

    // Calcula el precio por noche después de aplicar el descuento
    private void actualizarPrecio() {
        Habitacion habitacion = cmbHabitacion.getValue();
        if (habitacion == null) {
            lblPrecio.setText("");
            return;
        }

        try {
            int descuento = Integer.parseInt(txtDescuento.getText().trim().replace("%", ""));
            if (descuento < 1 || descuento > 90) {
                lblPrecio.setText("El descuento debe estar entre 1% y 90%");
                return;
            }

            // Utiliza BigDecimal para calcular el descuento con dos decimales
            BigDecimal precio = habitacion.getPrecioNoche();
            BigDecimal conOferta = precio
                    .multiply(BigDecimal.valueOf(100 - descuento))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            lblPrecio.setText("Precio con oferta: $" + conOferta + " por noche (antes $" + precio + ")");
        } catch (NumberFormatException e) {
            lblPrecio.setText("Precio normal: $" + habitacion.getPrecioNoche() + " por noche");
        }
    }

    // Ejecuta las consultas en otro hilo para evitar que la ventana se congele
    private void ejecutar(Task<?> tarea) {
        Thread hilo = new Thread(tarea, "supabase-ofertas");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Obtiene el mensaje del error ocurrido durante la operación
    private String mensaje(Throwable error) {
        return error == null || error.getMessage() == null ? "Ocurrió un error inesperado" : error.getMessage();
    }

    // Muestra los errores en una alerta y en la ventana
    private void mostrarError(String mensaje) {
        lblMensaje.setText(mensaje);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
