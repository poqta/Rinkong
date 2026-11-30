package ni.edu.uam.rinkong.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;

import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Huesped;
import ni.edu.uam.rinkong.model.Reserva;

import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.HuespedService;
import ni.edu.uam.rinkong.service.ReservaService;
import ni.edu.uam.rinkong.servicioweb.Oferta;
import ni.edu.uam.rinkong.servicioweb.OfertaService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public class ReservaController {

    @FXML
    private ComboBox<Habitacion> cmbHabitacion;
    @FXML
    private ComboBox<Huesped> cmbHuesped;
    @FXML
    private DatePicker dpFechaEntrada;
    @FXML
    private DatePicker dpFechaSalida;
    @FXML
    private ComboBox<String> cmbEstado;
    @FXML
    private TableView<Reserva> tablaReservas;
    @FXML
    private TableColumn<Reserva, Long> colId;
    @FXML
    private TableColumn<Reserva, String> colHabitacion;
    @FXML
    private TableColumn<Reserva, String> colHuesped;
    @FXML
    private TableColumn<Reserva, LocalDate> colFechaEntrada;
    @FXML
    private TableColumn<Reserva, LocalDate> colFechaSalida;
    @FXML
    private TableColumn<Reserva, String> colEstado;
    @FXML
    private Button btnGuardar;
    @FXML
    private Button btnActualizar;
    @FXML
    private Button btnCancelar;
    @FXML
    private Button btnFinalizar;
    @FXML
    private Button btnLimpiar;
    @FXML
    private Label lblMensaje;
    @FXML
    private Label lblCuenta;

    // Permite usar los métodos de los Service para trabajar con reservas, habitaciones y huéspedes
    private final ReservaService servicio = new ReservaService();
    private final HabitacionService habitacionService = new HabitacionService();
    private final HuespedService huespedService = new HuespedService();

    private final ObservableList<Reserva> reservas =
            FXCollections.observableArrayList();

    private Reserva seleccionada;

    // Servicio web de Supabase (ofertas). Si no se puede crear, la cuenta sale sin descuento.
    private OfertaService ofertaService;
    // Para ignorar respuestas viejas si el usuario cambia rápido de habitación o fechas
    private int consultaActual = 0;

    // Configura las columnas, los ComboBox y carga los registros al abrir la ventana
    @FXML
    public void initialize() {

        colId.setCellValueFactory(
                new PropertyValueFactory<>("idReserva"));

        colHabitacion.setCellValueFactory(datos ->
                new javafx.beans.property.SimpleStringProperty(
                        datos.getValue().getHabitacion().getNumero()));

        colHuesped.setCellValueFactory(datos ->
                new javafx.beans.property.SimpleStringProperty(
                        datos.getValue().getHuesped().getNombre() + " " +
                                datos.getValue().getHuesped().getApellido()));

        colFechaEntrada.setCellValueFactory(
                new PropertyValueFactory<>("fechaEntrada"));

        colFechaSalida.setCellValueFactory(
                new PropertyValueFactory<>("fechaSalida"));

        colEstado.setCellValueFactory(
                new PropertyValueFactory<>("estado"));

        cmbEstado.setItems(FXCollections.observableArrayList(
                "Confirmada", "Cancelada", "Finalizada"
        ));

        cmbEstado.setValue("Confirmada");
        cmbEstado.setDisable(true);

        configurarCombos();

        tablaReservas.setItems(reservas);

        // Al seleccionar una fila, coloca sus datos en el formulario
        tablaReservas.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, actual) -> seleccionar(actual));

        cargarDatos();

        // La cuenta se recalcula cuando cambia la habitación o las fechas
        try {
            ofertaService = new OfertaService();
        } catch (RuntimeException e) {
            ofertaService = null;
        }
        cmbHabitacion.valueProperty().addListener((obs, a, b) -> actualizarCuenta());
        dpFechaEntrada.valueProperty().addListener((obs, a, b) -> actualizarCuenta());
        dpFechaSalida.valueProperty().addListener((obs, a, b) -> actualizarCuenta());
    }

    /**
     * Cuenta del huésped: noches x precio, y si Supabase tiene una oferta vigente
     * para esa habitación en esas fechas, se aplica el descuento.
     * Es informativa: no se guarda en PostgreSQL.
     */
    private void actualizarCuenta() {
        Habitacion habitacion = cmbHabitacion.getValue();
        LocalDate entrada = dpFechaEntrada.getValue();
        LocalDate salida = dpFechaSalida.getValue();
        int miConsulta = ++consultaActual;

        if (habitacion == null || entrada == null || salida == null) {
            lblCuenta.setText("Seleccione habitación y fechas");
            return;
        }
        if (!salida.isAfter(entrada)) {
            lblCuenta.setText("La fecha de salida debe ser posterior a la entrada");
            return;
        }

        // Calcula las noches y el subtotal antes de aplicar posibles ofertas
        long noches = ChronoUnit.DAYS.between(entrada, salida);
        BigDecimal precio = habitacion.getPrecioNoche();
        BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(noches));
        String base = "Hab. " + habitacion.getNumero() + " · " + noches + " noche(s) × $" + precio
                + " = $" + subtotal.setScale(2, RoundingMode.HALF_UP);

        if (ofertaService == null) {
            lblCuenta.setText(base + "\nTOTAL A PAGAR: $" + subtotal.setScale(2, RoundingMode.HALF_UP)
                    + "\n(Ofertas no disponibles)");
            return;
        }

        lblCuenta.setText(base + "\nBuscando ofertas en Supabase...");

        // Consulta Supabase en segundo plano para no detener la interfaz
        Task<Optional<Oferta>> tarea = new Task<>() {
            @Override
            protected Optional<Oferta> call() {
                return ofertaService.buscarMejorOferta(habitacion.getNumero(), entrada, salida);
            }
        };
        tarea.setOnSucceeded(e -> {
            // Evita mostrar resultados de una consulta anterior
            if (miConsulta != consultaActual) return;   // ya cambiaron los datos
            Optional<Oferta> oferta = tarea.getValue();
            if (oferta.isEmpty()) {
                lblCuenta.setText(base + "\nSin ofertas para estas fechas"
                        + "\nTOTAL A PAGAR: $" + subtotal.setScale(2, RoundingMode.HALF_UP));
                return;
            }
            Oferta o = oferta.get();
            // Calcula el descuento y el total final con dos decimales
            BigDecimal descuento = subtotal.multiply(BigDecimal.valueOf(o.descuento()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = subtotal.subtract(descuento).setScale(2, RoundingMode.HALF_UP);
            lblCuenta.setText(base
                    + "\nOferta \"" + o.titulo() + "\" (-" + o.descuento() + "%): -$" + descuento
                    + "\nTOTAL A PAGAR: $" + total);
        });
        tarea.setOnFailed(e -> {
            if (miConsulta != consultaActual) return;
            lblCuenta.setText(base + "\nNo se pudieron consultar las ofertas"
                    + "\nTOTAL A PAGAR: $" + subtotal.setScale(2, RoundingMode.HALF_UP));
        });

        // Ejecuta la consulta web en un hilo independiente
        Thread hilo = new Thread(tarea, "supabase-cuenta");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Define cómo se muestran las habitaciones y los huéspedes en las listas
    private void configurarCombos() {

        cmbHabitacion.setConverter(new StringConverter<>() {

            @Override
            public String toString(Habitacion habitacion) {
                if (habitacion == null) return "";

                return habitacion.getNumero() + " - " +
                        habitacion.getTipo();
            }

            @Override
            public Habitacion fromString(String texto) {
                return null;
            }
        });

        cmbHuesped.setConverter(new StringConverter<>() {

            @Override
            public String toString(Huesped huesped) {
                if (huesped == null) return "";

                return huesped.getNombre() + " " +
                        huesped.getApellido();
            }

            @Override
            public Huesped fromString(String texto) {
                return null;
            }
        });
    }

    // Consulta los registros de PostgreSQL y actualiza los controles
    private void cargarDatos() {
        try {
            cmbHabitacion.setItems(FXCollections.observableArrayList(
                    habitacionService.listar()
            ));

            cmbHuesped.setItems(FXCollections.observableArrayList(
                    huespedService.listar()
            ));

            reservas.setAll(servicio.listar());

        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Lee el formulario y solicita guardar una nueva reserva
    @FXML
    public void Guardar() {
        try {
            Reserva reserva = leerFormulario();

            if (!"Disponible".equals(
                    reserva.getHabitacion().getEstado())) {
                throw new IllegalArgumentException(
                        "La habitación no está disponible");
            }

            servicio.guardar(reserva);

            limpiarFormulario();
            cargarDatos();
            mostrarMensaje("Reserva guardada correctamente");

        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Actualiza la reserva seleccionada conservando su identificador
    @FXML
    public void Actualizar() {

        if (seleccionada == null) {
            mostrarError(new IllegalArgumentException(
                    "Seleccione una reserva"));
            return;
        }

        try {
            Reserva reserva = leerFormulario();

            reserva.setIdReserva(seleccionada.getIdReserva());

            servicio.actualizar(reserva);

            limpiarFormulario();
            cargarDatos();

            mostrarMensaje("Reserva actualizada correctamente");

        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Cambia el estado de una reserva confirmada a Cancelada
    @FXML
    public void Cancelar() {

        if (seleccionada == null) {
            mostrarError(new IllegalArgumentException(
                    "Seleccione una reserva"));
            return;
        }

        try {
            if (!"Confirmada".equals(seleccionada.getEstado())) {
                throw new IllegalArgumentException(
                        "Solo se pueden cancelar reservas confirmadas");
            }

            servicio.cancelar(seleccionada.getIdReserva());

            limpiarFormulario();
            cargarDatos();
            mostrarMensaje("Reserva cancelada correctamente");

        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Check-out: pasa la reserva seleccionada de Confirmada a Finalizada
    @FXML
    public void Finalizar() {

        if (seleccionada == null) {
            mostrarError(new IllegalArgumentException(
                    "Seleccione una reserva"));
            return;
        }

        try {
            if (!"Confirmada".equals(seleccionada.getEstado())) {
                throw new IllegalArgumentException(
                        "Solo se pueden finalizar reservas confirmadas");
            }

            servicio.finalizar(seleccionada.getIdReserva());

            limpiarFormulario();
            cargarDatos();
            mostrarMensaje("Reserva finalizada correctamente");

        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    @FXML
    public void Limpiar() {
        limpiarFormulario();
    }

    // Obtiene los datos del formulario y verifica que las fechas sean válidas
    private Reserva leerFormulario() {

        Habitacion habitacion = cmbHabitacion.getValue();
        Huesped huesped = cmbHuesped.getValue();
        LocalDate entrada = dpFechaEntrada.getValue();
        LocalDate salida = dpFechaSalida.getValue();

        if (habitacion == null) {
            throw new IllegalArgumentException(
                    "Seleccione una habitación");
        }

        if (huesped == null) {
            throw new IllegalArgumentException(
                    "Seleccione un huésped");
        }

        if (entrada == null || salida == null) {
            throw new IllegalArgumentException(
                    "Seleccione las fechas de entrada y salida");
        }

        if (!salida.isAfter(entrada)) {
            throw new IllegalArgumentException(
                    "La fecha de salida debe ser posterior a la entrada");
        }

        return new Reserva(habitacion, huesped, entrada, salida);
    }

    // Muestra en el formulario la reserva seleccionada en la tabla
    private void seleccionar(Reserva reserva) {

        seleccionada = reserva;

        if (reserva == null) return;

        cmbHabitacion.setValue(reserva.getHabitacion());
        cmbHuesped.setValue(reserva.getHuesped());

        dpFechaEntrada.setValue(reserva.getFechaEntrada());
        dpFechaSalida.setValue(reserva.getFechaSalida());

        cmbEstado.setValue(reserva.getEstado());
    }

    // Limpia los campos y quita la selección actual
    private void limpiarFormulario() {

        seleccionada = null;

        tablaReservas.getSelectionModel().clearSelection();

        cmbHabitacion.getSelectionModel().clearSelection();
        cmbHuesped.getSelectionModel().clearSelection();

        dpFechaEntrada.setValue(null);
        dpFechaSalida.setValue(null);

        cmbEstado.setValue("Confirmada");

        lblMensaje.setText("");
    }

    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje);
    }

    // Muestra los errores mediante una alerta y un mensaje en la ventana
    private void mostrarError(RuntimeException e) {

        String mensaje = e.getMessage() != null
                ? e.getMessage()
                : "Ocurrió un error inesperado";

        lblMensaje.setText(mensaje);

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
