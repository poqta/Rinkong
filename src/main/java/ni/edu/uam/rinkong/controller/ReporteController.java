package ni.edu.uam.rinkong.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Huesped;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.reporte.ReporteHabitacionService;
import ni.edu.uam.rinkong.reporte.ReporteReservaService;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.HuespedService;
import ni.edu.uam.rinkong.service.ReservaService;

import java.awt.Desktop;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Ventana de reportes: el usuario filtra las reservas (por huésped, habitación, estado y fechas),
 * ve la vista previa en la tabla y genera el PDF en la carpeta que elija.
 */
public class ReporteController {

    // Opciones que permiten consultar sin aplicar filtros de huésped, habitación o estado
    private static final String TODOS = "Todos";
    private static final String TODOS_HUESPEDES = "Todos los huéspedes";
    private static final String TODAS_HABITACIONES = "Todas las habitaciones";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    private ComboBox<Object> cmbHuesped;
    @FXML
    private ComboBox<Object> cmbHabitacion;
    @FXML
    private ComboBox<String> cmbEstado;
    @FXML
    private DatePicker dpDesde;
    @FXML
    private DatePicker dpHasta;
    @FXML
    private TableView<Reserva> tablaReporte;
    @FXML
    private TableColumn<Reserva, Long> colId;
    @FXML
    private TableColumn<Reserva, String> colHabitacion;
    @FXML
    private TableColumn<Reserva, String> colHuesped;
    @FXML
    private TableColumn<Reserva, LocalDate> colEntrada;
    @FXML
    private TableColumn<Reserva, LocalDate> colSalida;
    @FXML
    private TableColumn<Reserva, String> colEstado;
    @FXML
    private Button btnGenerar;
    @FXML
    private Button btnGenerarHabitaciones;
    @FXML
    private Label lblResultado;
    @FXML
    private Label lblMensaje;

    // Servicios utilizados para consultar los datos y generar los reportes PDF
    private final ReservaService reservaService = new ReservaService();
    private final HabitacionService habitacionService = new HabitacionService();
    private final HuespedService huespedService = new HuespedService();
    private final ReporteReservaService reporteService = new ReporteReservaService();
    private final ReporteHabitacionService reporteHabitacionService = new ReporteHabitacionService();

    private final ObservableList<Reserva> resultados = FXCollections.observableArrayList();

    // Configura la vista previa y carga las opciones de filtros al abrir la ventana
    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("idReserva"));
        colHabitacion.setCellValueFactory(datos ->
                new SimpleStringProperty(datos.getValue().getHabitacion().getNumero()));
        colHuesped.setCellValueFactory(datos ->
                new SimpleStringProperty(datos.getValue().getHuesped().getNombre() + " "
                        + datos.getValue().getHuesped().getApellido()));
        colEntrada.setCellValueFactory(new PropertyValueFactory<>("fechaEntrada"));
        colSalida.setCellValueFactory(new PropertyValueFactory<>("fechaSalida"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        tablaReporte.setItems(resultados);

        cmbEstado.setItems(FXCollections.observableArrayList(TODOS, "Confirmada", "Cancelada", "Finalizada"));
        cmbEstado.setValue(TODOS);

        // Muestra el nombre y documento del huésped en el ComboBox
        cmbHuesped.setConverter(new StringConverter<>() {
            @Override
            public String toString(Object valor) {
                if (valor instanceof Huesped huesped) {
                    return huesped.getNombre() + " " + huesped.getApellido()
                            + " (" + huesped.getDocumento() + ")";
                }
                return valor == null ? "" : valor.toString();
            }

            @Override
            public Object fromString(String texto) {
                return null;
            }
        });

        // Muestra número y tipo de habitación en el ComboBox
        cmbHabitacion.setConverter(new StringConverter<>() {
            @Override
            public String toString(Object valor) {
                if (valor instanceof Habitacion habitacion) {
                    return habitacion.getNumero() + " - " + habitacion.getTipo();
                }
                return valor == null ? "" : valor.toString();
            }

            @Override
            public Object fromString(String texto) {
                return null;
            }
        });

        try {
            // Se agrega "Todos" antes de los registros para poder quitar cada filtro
            ObservableList<Object> huespedes = FXCollections.observableArrayList();
            huespedes.add(TODOS_HUESPEDES);
            huespedes.addAll(huespedService.listar());
            cmbHuesped.setItems(huespedes);
            cmbHuesped.setValue(TODOS_HUESPEDES);

            ObservableList<Object> habitaciones = FXCollections.observableArrayList();
            habitaciones.add(TODAS_HABITACIONES);
            habitaciones.addAll(habitacionService.listar());
            cmbHabitacion.setItems(habitaciones);
            cmbHabitacion.setValue(TODAS_HABITACIONES);

            Buscar();
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    /** Aplica los filtros y muestra el resultado en la tabla (vista previa). */
    @FXML
    public void Buscar() {
        try {
            resultados.setAll(consultar());
            lblResultado.setText(resultados.size() + " reserva(s) encontradas");
            lblMensaje.setText("");
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    /** Quita todos los filtros: muestra todas las reservas. */
    @FXML
    public void LimpiarFiltros() {
        cmbHuesped.setValue(TODOS_HUESPEDES);
        cmbHabitacion.setValue(TODAS_HABITACIONES);
        cmbEstado.setValue(TODOS);
        dpDesde.setValue(null);
        dpHasta.setValue(null);
        Buscar();
    }

    /** Pide dónde guardar el PDF y lo genera con JasperReports. */
    @FXML
    public void GenerarPdf() {
        List<Reserva> reservas;
        try {
            reservas = consultar();
            resultados.setAll(reservas);
            lblResultado.setText(reservas.size() + " reserva(s) encontradas");
        } catch (RuntimeException e) {
            mostrarError(e);
            return;
        }

        if (reservas.isEmpty()) {
            mostrarError(new IllegalArgumentException(
                    "No hay reservas con los filtros seleccionados. Cambie los filtros e intente de nuevo."));
            return;
        }

        // Pasa las reservas filtradas y su descripción al generador del reporte
        final String descripcion = describirFiltros();
        guardarPdf("Reporte_Reservas",
                destino -> reporteService.generarPdf(reservas, descripcion, destino));
    }

    /**
     * Reporte de TODAS las habitaciones (ocupadas o no) con su estado, el huésped y las fechas
     * de su reserva, y un resumen con el total de habitaciones y huéspedes. No usa los filtros.
     */
    @FXML
    public void GenerarPdfHabitaciones() {
        final List<Habitacion> habitaciones;
        final List<Reserva> confirmadas;
        final int totalHuespedes;
        try {
            habitaciones = habitacionService.listar();
            confirmadas = reservaService.filtrar(null, null, "Confirmada", null, null);
            totalHuespedes = huespedService.listar().size();
        } catch (RuntimeException e) {
            mostrarError(e);
            return;
        }

        if (habitaciones.isEmpty()) {
            mostrarError(new IllegalArgumentException("No hay habitaciones registradas"));
            return;
        }

        guardarPdf("Reporte_Habitaciones",
                destino -> reporteHabitacionService.generarPdf(habitaciones, confirmadas, totalHuespedes, destino));
    }

    /**
     * Pide al usuario dónde guardar el PDF y lo genera en segundo plano
     * (así la ventana no se congela mientras JasperReports trabaja).
     */
    private void guardarPdf(String nombreBase, Function<Path, Path> generador) {
        // Deja que el usuario elija el nombre y la ubicación del PDF
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar reporte");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
        selector.setInitialFileName(nombreBase + "_"
                + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".pdf");
        File carpetaDocumentos = new File(System.getProperty("user.home"), "Documents");
        if (carpetaDocumentos.isDirectory()) {
            selector.setInitialDirectory(carpetaDocumentos);
        }

        Window ventana = tablaReporte.getScene().getWindow();
        File archivo = selector.showSaveDialog(ventana);
        if (archivo == null) {
            lblMensaje.setText("Generación cancelada");
            return;
        }
        if (!archivo.getName().toLowerCase().endsWith(".pdf")) {
            archivo = new File(archivo.getParentFile(), archivo.getName() + ".pdf");
        }
        final Path destino = archivo.toPath();

        // Genera el PDF en segundo plano para no congelar la ventana
        Task<Path> tarea = new Task<>() {
            @Override
            protected Path call() {
                return generador.apply(destino);
            }
        };
        tarea.setOnRunning(e -> {
            btnGenerar.setDisable(true);
            btnGenerarHabitaciones.setDisable(true);
            lblMensaje.setText("Generando reporte...");
        });
        // Al terminar, habilita los botones y permite abrir el archivo generado
        tarea.setOnSucceeded(e -> {
            btnGenerar.setDisable(false);
            btnGenerarHabitaciones.setDisable(false);
            lblMensaje.setText("Reporte guardado en: " + tarea.getValue());
            preguntarAbrir(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            btnGenerar.setDisable(false);
            btnGenerarHabitaciones.setDisable(false);
            Throwable error = tarea.getException();
            mostrarError(error instanceof RuntimeException re ? re
                    : new IllegalStateException(error == null ? null : error.getMessage(), error));
        });

        // Inicia la tarea en un hilo independiente
        Thread hilo = new Thread(tarea, "generar-reporte");
        hilo.setDaemon(true);
        hilo.start();
    }

    // ================================================================ AUXILIARES

    // Convierte las opciones "Todos" en filtros vacíos (null)
    private List<Reserva> consultar() {
        Object valorHuesped = cmbHuesped.getValue();
        Object valorHabitacion = cmbHabitacion.getValue();
        Huesped huesped = valorHuesped instanceof Huesped h ? h : null;
        Habitacion habitacion = valorHabitacion instanceof Habitacion h ? h : null;
        String estado = TODOS.equals(cmbEstado.getValue()) ? null : cmbEstado.getValue();

        return reservaService.filtrar(
                huesped == null ? null : huesped.getIdHuesped(),
                habitacion == null ? null : habitacion.getIdHabitacion(),
                estado,
                dpDesde.getValue(),
                dpHasta.getValue());
    }

    /** Texto con los filtros usados, para imprimirlo en el encabezado del PDF. */
    private String describirFiltros() {
        List<String> partes = new ArrayList<>();
        if (cmbHuesped.getValue() instanceof Huesped) {
            partes.add("Huésped: " + cmbHuesped.getConverter().toString(cmbHuesped.getValue()));
        }
        if (cmbHabitacion.getValue() instanceof Habitacion) {
            partes.add("Habitación: " + cmbHabitacion.getConverter().toString(cmbHabitacion.getValue()));
        }
        if (cmbEstado.getValue() != null && !TODOS.equals(cmbEstado.getValue())) {
            partes.add("Estado: " + cmbEstado.getValue());
        }
        if (dpDesde.getValue() != null) {
            partes.add("Desde: " + dpDesde.getValue().format(FECHA));
        }
        if (dpHasta.getValue() != null) {
            partes.add("Hasta: " + dpHasta.getValue().format(FECHA));
        }
        return partes.isEmpty() ? "Todas las reservas" : String.join("   ·   ", partes);
    }

    // Pregunta si se desea abrir el PDF después de guardarlo
    private void preguntarAbrir(Path archivo) {
        ButtonType abrir = new ButtonType("Abrir PDF", ButtonBar.ButtonData.OK_DONE);
        ButtonType cerrar = new ButtonType("Cerrar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = new Alert(Alert.AlertType.INFORMATION,
                "El reporte se guardó en:\n" + archivo, abrir, cerrar);
        alerta.setTitle("Reporte generado");
        alerta.setHeaderText("Reporte generado correctamente");
        alerta.initOwner(tablaReporte.getScene().getWindow());

        Optional<ButtonType> respuesta = alerta.showAndWait();
        if (respuesta.isPresent() && respuesta.get() == abrir) {
            try {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(archivo.toFile());
                }
            } catch (Exception e) {
                lblMensaje.setText("No se pudo abrir el PDF automáticamente. Búsquelo en: " + archivo);
            }
        }
    }

    // Muestra los errores de la consulta o generación del reporte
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
