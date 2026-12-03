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

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;
import ni.edu.uam.rinkong.componentes.ComboBuscable;
import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Huesped;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.reporte.ReporteHabitacionService;
import ni.edu.uam.rinkong.reporte.ReporteReservaService;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.HuespedService;
import ni.edu.uam.rinkong.service.ReservaService;

import javax.swing.SwingUtilities;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Ventana de reportes: el usuario filtra las reservas (por huésped, habitación, estado y fechas),
 * ve la vista previa en la tabla, abre el reporte en el visor de JasperReports para revisar
 * los datos y, desde el visor, lo guarda en PDF en la carpeta que elija.
 */
public class ReporteController {

    // Opciones que permiten consultar sin aplicar filtros de huésped, habitación o estado
    private static final String TODOS = "Todos";
    private static final String TODOS_HUESPEDES = "Todos los huéspedes";
    private static final String TODAS_HABITACIONES = "Todas las habitaciones";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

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
    private TableColumn<Reserva, String> colEntrada;
    @FXML
    private TableColumn<Reserva, String> colSalida;
    @FXML
    private TableColumn<Reserva, String> colEstado;
    @FXML
    private Button btnGenerar;
    @FXML
    private Button btnGenerarHabitaciones;
    @FXML
    private Button btnGuardarReservas;
    @FXML
    private Button btnGuardarHabitaciones;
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

    // ComboBox en los que se puede escribir para buscar
    private ComboBuscable<Object> buscadorHuesped;
    private ComboBuscable<Object> buscadorHabitacion;
    private ComboBuscable<String> buscadorEstado;

    // Configura la vista previa y carga las opciones de filtros al abrir la ventana
    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("idReserva"));
        colHabitacion.setCellValueFactory(datos ->
                new SimpleStringProperty(datos.getValue().getHabitacion().getNumero()));
        colHuesped.setCellValueFactory(datos ->
                new SimpleStringProperty(datos.getValue().getHuesped().getNombre() + " "
                        + datos.getValue().getHuesped().getApellido()));
        // Fecha y hora de check-in / check-out
        colEntrada.setCellValueFactory(datos ->
                new SimpleStringProperty(datos.getValue().getEntrada().format(FECHA_HORA)));
        colSalida.setCellValueFactory(datos ->
                new SimpleStringProperty(datos.getValue().getSalida().format(FECHA_HORA)));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        Insignias.aplicar(colEstado);
        tablaReporte.setItems(resultados);

        buscadorEstado = ComboBuscable.aplicar(cmbEstado, estado -> estado);
        buscadorEstado.setDatos(List.of(TODOS, "Confirmada", "En curso", "Cancelada", "Finalizada"));
        buscadorEstado.seleccionar(TODOS);

        // Muestra el nombre y documento del huésped (se puede buscar por cualquiera de los dos)
        buscadorHuesped = ComboBuscable.aplicar(cmbHuesped, valor -> {
            if (valor instanceof Huesped huesped) {
                return huesped.getNombre() + " " + huesped.getApellido()
                        + " (" + huesped.getDocumento() + ")";
            }
            return String.valueOf(valor);
        });

        // Muestra número y tipo de habitación
        buscadorHabitacion = ComboBuscable.aplicar(cmbHabitacion, valor -> {
            if (valor instanceof Habitacion habitacion) {
                return habitacion.getNumero() + " - " + habitacion.getTipo();
            }
            return String.valueOf(valor);
        });

        try {
            // Se agrega "Todos" antes de los registros para poder quitar cada filtro
            List<Object> huespedes = new ArrayList<>();
            huespedes.add(TODOS_HUESPEDES);
            huespedes.addAll(huespedService.listar());
            buscadorHuesped.setDatos(huespedes);
            buscadorHuesped.seleccionar(TODOS_HUESPEDES);

            List<Object> habitaciones = new ArrayList<>();
            habitaciones.add(TODAS_HABITACIONES);
            habitaciones.addAll(habitacionService.listar());
            buscadorHabitacion.setDatos(habitaciones);
            buscadorHabitacion.seleccionar(TODAS_HABITACIONES);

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
        buscadorHuesped.seleccionar(TODOS_HUESPEDES);
        buscadorHabitacion.seleccionar(TODAS_HABITACIONES);
        buscadorEstado.seleccionar(TODOS);
        dpDesde.setValue(null);
        dpHasta.setValue(null);
        Buscar();
    }

    /** Llena el reporte de reservas con JasperReports y lo abre en el visor (antes del PDF). */
    @FXML
    public void GenerarPdf() {
        prepararReservas(false);
    }

    /** Genera el PDF de reservas y lo guarda, sin abrir la vista previa. */
    @FXML
    public void GuardarPdfReservas() {
        prepararReservas(true);
    }

    private void prepararReservas(boolean guardar) {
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
        procesarReporte(guardar, "Reporte de reservas", "Reporte_Reservas",
                () -> reporteService.llenar(reservas, descripcion));
    }

    /**
     * Reporte de TODAS las habitaciones (ocupadas o no) con su estado, el huésped y las fechas
     * de su reserva, y un resumen con el total de habitaciones y huéspedes. No usa los filtros.
     */
    @FXML
    public void GenerarPdfHabitaciones() {
        prepararHabitaciones(false);
    }

    /** Genera el PDF de habitaciones y lo guarda, sin abrir la vista previa. */
    @FXML
    public void GuardarPdfHabitaciones() {
        prepararHabitaciones(true);
    }

    private void prepararHabitaciones(boolean guardar) {
        final List<Habitacion> habitaciones;
        final List<Reserva> confirmadas;
        final int totalHuespedes;
        try {
            habitaciones = habitacionService.listar();
            // Reservas activas: confirmadas y en curso (huésped ya alojado)
            confirmadas = reservaService.listar().stream().filter(Reserva::esActiva).toList();
            totalHuespedes = huespedService.listar().size();
        } catch (RuntimeException e) {
            mostrarError(e);
            return;
        }

        if (habitaciones.isEmpty()) {
            mostrarError(new IllegalArgumentException("No hay habitaciones registradas"));
            return;
        }

        procesarReporte(guardar, "Reporte de habitaciones", "Reporte_Habitaciones",
                () -> reporteHabitacionService.llenar(habitaciones, confirmadas, totalHuespedes));
    }

    /**
     * Llena el reporte en segundo plano (así la ventana no se congela mientras JasperReports
     * trabaja) y lo muestra en el visor. Desde el visor el usuario decide si guarda el PDF.
     */
    private void procesarReporte(boolean guardar, String titulo, String nombreArchivo, Supplier<JasperPrint> llenado) {
        Task<JasperPrint> tarea = new Task<>() {
            @Override
            protected JasperPrint call() {
                return llenado.get();
            }
        };
        tarea.setOnRunning(e -> {
            bloquearBotones(true);
            lblMensaje.setText("Preparando el reporte...");
        });
        tarea.setOnSucceeded(e -> {
            bloquearBotones(false);
            lblMensaje.setText("Vista previa abierta. Use el icono de guardar para generar el PDF.");

            JasperPrint impresion = tarea.getValue();
            // Nombre sugerido del reporte
            impresion.setName(nombreArchivo);

            if (guardar) {
                guardarPdf(impresion, nombreArchivo);
                return;
            }

            // JasperViewer es de Swing, por eso se abre en el hilo de Swing
            SwingUtilities.invokeLater(() -> {
                // false: al cerrar el visor no se cierra la aplicación
                JasperViewer visor = new JasperViewer(impresion, false);
                visor.setTitle("Vista previa · " + titulo);
                visor.setVisible(true);
                visor.toFront();
            });
        });
        tarea.setOnFailed(e -> {
            bloquearBotones(false);
            Throwable error = tarea.getException();
            mostrarError(error instanceof RuntimeException re ? re
                    : new IllegalStateException(error == null ? null : error.getMessage(), error));
        });

        // Inicia la tarea en un hilo independiente
        Thread hilo = new Thread(tarea, "llenar-reporte");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Pregunta dónde guardar y exporta el reporte a PDF
    private void guardarPdf(JasperPrint impresion, String nombreArchivo) {
        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar reporte en PDF");
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
        selector.setInitialFileName(nombreArchivo + "_" + LocalDate.now() + ".pdf");

        Window ventana = tablaReporte.getScene().getWindow();
        File archivo = selector.showSaveDialog(ventana);
        if (archivo == null) {
            lblMensaje.setText("Guardado cancelado");
            return;
        }

        try {
            JasperExportManager.exportReportToPdfFile(impresion, archivo.getAbsolutePath());
            lblMensaje.setText("PDF guardado en: " + archivo.getAbsolutePath());
        } catch (JRException ex) {
            mostrarError(new IllegalStateException("No se pudo generar el PDF: " + ex.getMessage(), ex));
        }
    }

    // Evita que se presionen los botones mientras se prepara un reporte
    private void bloquearBotones(boolean bloquear) {
        btnGenerar.setDisable(bloquear);
        btnGenerarHabitaciones.setDisable(bloquear);
        btnGuardarReservas.setDisable(bloquear);
        btnGuardarHabitaciones.setDisable(bloquear);
    }

    // ================================================================ AUXILIARES

    // Convierte las opciones "Todos" en filtros vacíos (null)
    private List<Reserva> consultar() {
        Object valorHuesped = cmbHuesped.getValue();
        Object valorHabitacion = cmbHabitacion.getValue();
        Huesped huesped = valorHuesped instanceof Huesped h ? h : null;
        Habitacion habitacion = valorHabitacion instanceof Habitacion h ? h : null;
        String estado = cmbEstado.getValue() == null || TODOS.equals(cmbEstado.getValue())
                ? null : cmbEstado.getValue();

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