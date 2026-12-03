package ni.edu.uam.rinkong.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import ni.edu.uam.rinkong.componentes.BuscadorTabla;
import ni.edu.uam.rinkong.componentes.ComboBuscable;
import ni.edu.uam.rinkong.model.Configuracion;
import ni.edu.uam.rinkong.service.ConfiguracionService;
import ni.edu.uam.rinkong.service.CuentaService;
import ni.edu.uam.rinkong.service.Moneda;
import ni.edu.uam.rinkong.componentes.Dialogos;
import ni.edu.uam.rinkong.componentes.ExportadorCsv;
import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.componentes.Notificacion;
import ni.edu.uam.rinkong.componentes.SelectorHora;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public class ReservaController {

    // Formato de fecha y hora en la tabla (ej. 01/12/2026 14:00)
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private ComboBox<Habitacion> cmbHabitacion;
    @FXML
    private ComboBox<Huesped> cmbHuesped;
    @FXML
    private DatePicker dpFechaEntrada;
    @FXML
    private DatePicker dpFechaSalida;
    @FXML
    private SelectorHora hrEntrada;
    @FXML
    private SelectorHora hrSalida;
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
    private TableColumn<Reserva, String> colFechaEntrada;
    @FXML
    private TableColumn<Reserva, String> colFechaSalida;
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
    private Button btnCheckIn;
    @FXML
    private Label lblEstadia;
    @FXML
    private Button btnCuenta;
    @FXML
    private Button btnLimpiar;
    @FXML
    private Label lblMensaje;
    @FXML
    private Label lblCuenta;
    @FXML
    private TextField txtBuscar;
    @FXML
    private Label lblConteo;

    // Permite usar los métodos de los Service para trabajar con reservas, habitaciones y huéspedes
    private final ReservaService servicio = new ReservaService();
    private final HabitacionService habitacionService = new HabitacionService();
    private final HuespedService huespedService = new HuespedService();

    private final ObservableList<Reserva> reservas =
            FXCollections.observableArrayList();

    private Reserva seleccionada;

    // ComboBox de habitación y huésped en los que se puede escribir para buscar
    private ComboBuscable<Habitacion> buscadorHabitacion;
    private ComboBuscable<Huesped> buscadorHuesped;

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

        // Fecha y hora de check-in / check-out
        colFechaEntrada.setCellValueFactory(datos ->
                new javafx.beans.property.SimpleStringProperty(
                        formatear(datos.getValue().getEntrada())));

        colFechaSalida.setCellValueFactory(datos ->
                new javafx.beans.property.SimpleStringProperty(
                        formatear(datos.getValue().getSalida())));

        // Horas habituales del hotel; se pueden cambiar en cada reserva
        hrEntrada.setHora(ConfiguracionService.actual().getHoraCheckIn());
        hrSalida.setHora(ConfiguracionService.actual().getHoraCheckOut());

        colEstado.setCellValueFactory(
                new PropertyValueFactory<>("estado"));

        cmbEstado.setItems(FXCollections.observableArrayList(
                Reserva.CONFIRMADA, Reserva.EN_CURSO, Reserva.CANCELADA, Reserva.FINALIZADA
        ));

        cmbEstado.setValue("Confirmada");
        cmbEstado.setDisable(true);

        configurarCombos();

        tablaReservas.setItems(reservas);

        // Búsqueda rápida sobre la tabla y estado con insignia de color
        BuscadorTabla.aplicar(tablaReservas, reservas, txtBuscar, r ->
                r.getIdReserva() + " " + r.getHabitacion().getNumero() + " " + r.getHabitacion().getTipo()
                        + " " + r.getHuesped().getNombre() + " " + r.getHuesped().getApellido()
                        + " " + r.getHuesped().getDocumento() + " " + r.getEstado()
                        + " " + formatear(r.getEntrada()) + " " + formatear(r.getSalida()),
                lblConteo);
        Insignias.aplicar(colEstado);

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
        String base = "Hab. " + habitacion.getNumero() + " · " + noches + " noche(s) × " + Moneda.usd(precio)
                + " = " + Moneda.usd(subtotal.setScale(2, RoundingMode.HALF_UP));

        if (ofertaService == null) {
            lblCuenta.setText(base + "\n" + estimado(subtotal) + "\n(Ofertas no disponibles)");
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
                lblCuenta.setText(base + "\nSin ofertas para estas fechas\n" + estimado(subtotal));
                return;
            }
            Oferta o = oferta.get();
            // Calcula el descuento y el total final con dos decimales
            BigDecimal descuento = subtotal.multiply(BigDecimal.valueOf(o.descuento()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = subtotal.subtract(descuento).setScale(2, RoundingMode.HALF_UP);
            lblCuenta.setText(base
                    + "\nOferta \"" + o.titulo() + "\" (-" + o.descuento() + "%): -" + Moneda.usd(descuento)
                    + "\n" + estimado(total));
        });
        tarea.setOnFailed(e -> {
            if (miConsulta != consultaActual) return;
            lblCuenta.setText(base + "\nNo se pudieron consultar las ofertas\n" + estimado(subtotal));
        });

        // Ejecuta la consulta web en un hilo independiente
        Thread hilo = new Thread(tarea, "supabase-cuenta");
        hilo.setDaemon(true);
        hilo.start();
    }

    // Total estimado con impuestos (IVA sobre todo, INTUR sobre el hospedaje) en US$ y C$
    private static String estimado(BigDecimal hospedaje) {
        Configuracion c = ConfiguracionService.actual();
        BigDecimal impuestos = hospedaje.multiply(c.getIva().add(c.getImpuestoTurismo()))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal total = hospedaje.add(impuestos).setScale(2, RoundingMode.HALF_UP);
        return "+ IVA " + c.getIva().stripTrailingZeros().toPlainString() + "% e INTUR "
                + c.getImpuestoTurismo().stripTrailingZeros().toPlainString() + "%: " + Moneda.usd(impuestos)
                + "\nTOTAL ESTIMADO: " + Moneda.ambos(total);
    }

    // Define cómo se muestran (y se buscan) las habitaciones y los huéspedes en las listas
    private void configurarCombos() {
        buscadorHabitacion = ComboBuscable.aplicar(cmbHabitacion,
                habitacion -> habitacion.getNumero() + " - " + habitacion.getTipo());

        // Se incluye el documento para poder buscar también por él
        buscadorHuesped = ComboBuscable.aplicar(cmbHuesped,
                huesped -> huesped.getNombre() + " " + huesped.getApellido()
                        + " (" + huesped.getDocumento() + ")");
    }

    // Consulta los registros de PostgreSQL y actualiza los controles
    private void cargarDatos() {
        try {
            buscadorHabitacion.setDatos(habitacionService.listar());
            buscadorHuesped.setDatos(huespedService.listar());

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

            if (!Dialogos.confirmar(tablaReservas,
                    "¿Cancelar la reserva #" + seleccionada.getIdReserva() + "?",
                    describir(seleccionada) + "\n\nLa reserva quedará como Cancelada y la habitación se liberará.",
                    "Cancelar reserva", true)) {
                return;
            }

            servicio.cancelar(seleccionada.getIdReserva());

            limpiarFormulario();
            cargarDatos();
            mostrarMensaje("Reserva cancelada correctamente");

        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Check-in: el huésped llegó. La reserva pasa de Confirmada a En curso
    @FXML
    public void CheckIn() {
        if (seleccionada == null) {
            mostrarError(new IllegalArgumentException("Seleccione una reserva"));
            return;
        }
        try {
            if (!Reserva.CONFIRMADA.equals(seleccionada.getEstado())) {
                throw new IllegalArgumentException("Solo se puede hacer check-in de reservas confirmadas");
            }
            String limpieza = seleccionada.getHabitacion().getEstadoLimpieza();
            if (limpieza != null && !Habitacion.LIMPIA.equals(limpieza) && !Dialogos.confirmar(tablaReservas,
                    "La habitación " + seleccionada.getHabitacion().getNumero() + " está marcada como \"" + limpieza + "\"",
                    "Lo normal es esperar a que limpieza la termine. ¿Desea hacer el check-in de todos modos?",
                    "Continuar", false)) {
                return;
            }
            if (!Dialogos.confirmar(tablaReservas,
                    "¿Registrar la llegada de " + seleccionada.getHuesped().getNombre() + "?",
                    describir(seleccionada) + "\n\nSe guardará la hora actual como hora real de llegada.",
                    "Hacer check-in", false)) {
                return;
            }
            Long id = seleccionada.getIdReserva();
            servicio.checkIn(id);
            limpiarFormulario();
            cargarDatos();
            mostrarMensaje("Check-in registrado: la reserva #" + id + " está en curso");
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Check-out: pasa la reserva seleccionada (Confirmada o En curso) a Finalizada
    @FXML
    public void Finalizar() {

        if (seleccionada == null) {
            mostrarError(new IllegalArgumentException(
                    "Seleccione una reserva"));
            return;
        }

        try {
            if (!seleccionada.esActiva()) {
                throw new IllegalArgumentException(
                        "Solo se pueden finalizar reservas confirmadas o en curso");
            }

            // Si la cuenta tiene saldo, se ofrece cobrar antes de hacer el check-out
            CuentaService.Cuenta cuenta = null;
            try {
                cuenta = new CuentaService().cuenta(seleccionada.getIdReserva());
            } catch (RuntimeException ignorada) {
                // Sin tablas de cuenta (migración pendiente): se hace el check-out normal
            }
            if (cuenta != null && cuenta.saldo().compareTo(new BigDecimal("0.01")) >= 0) {
                ButtonType cobrar = new ButtonType("Abrir cuenta y cobrar", ButtonBar.ButtonData.OK_DONE);
                ButtonType igual = new ButtonType("Check-out con saldo", ButtonBar.ButtonData.OTHER);
                ButtonType volver = new ButtonType("Volver", ButtonBar.ButtonData.CANCEL_CLOSE);
                Alert aviso = new Alert(Alert.AlertType.WARNING,
                        "La cuenta tiene un saldo pendiente de " + Moneda.ambos(cuenta.saldo())
                                + ".\n\nLo recomendable es cobrar antes de que el huésped se retire.", cobrar, igual, volver);
                aviso.setTitle("Saldo pendiente");
                aviso.setHeaderText("Saldo pendiente: " + Moneda.usd(cuenta.saldo()));
                aviso.initOwner(tablaReservas.getScene().getWindow());
                var respuesta = aviso.showAndWait().orElse(volver);
                if (respuesta == cobrar) {
                    Cuenta();
                    return;
                }
                if (respuesta != igual) {
                    return;
                }
            } else if (!Dialogos.confirmar(tablaReservas,
                    "¿Hacer el check-out de la reserva #" + seleccionada.getIdReserva() + "?",
                    describir(seleccionada) + "\n\nLa reserva quedará como Finalizada y la habitación pasará a limpieza."
                            + (cuenta != null ? "\nCuenta pagada: " + Moneda.usd(cuenta.total()) : ""),
                    "Hacer check-out", false)) {
                return;
            }

            servicio.finalizar(seleccionada.getIdReserva());

            limpiarFormulario();
            cargarDatos();
            mostrarMensaje("Check-out registrado: la habitación pasó a limpieza");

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

        return new Reserva(habitacion, huesped,
                entrada, hrEntrada.getHora(),
                salida, hrSalida.getHora());
    }

    // Muestra en el formulario la reserva seleccionada en la tabla
    private void seleccionar(Reserva reserva) {

        seleccionada = reserva;

        if (reserva == null) return;

        buscadorHabitacion.seleccionar(buscarPorId(buscadorHabitacion,
                reserva.getHabitacion(), Habitacion::getIdHabitacion));
        buscadorHuesped.seleccionar(buscarPorId(buscadorHuesped,
                reserva.getHuesped(), Huesped::getIdHuesped));

        dpFechaEntrada.setValue(reserva.getFechaEntrada());
        dpFechaSalida.setValue(reserva.getFechaSalida());
        hrEntrada.setHora(reserva.getHoraEntrada());
        hrSalida.setHora(reserva.getHoraSalida());

        cmbEstado.setValue(reserva.getEstado());
        actualizarBotones(reserva);
    }

    // Limpia los campos y quita la selección actual
    private void limpiarFormulario() {

        seleccionada = null;

        tablaReservas.getSelectionModel().clearSelection();

        buscadorHabitacion.limpiar();
        buscadorHuesped.limpiar();

        dpFechaEntrada.setValue(null);
        dpFechaSalida.setValue(null);
        hrEntrada.setHora(ConfiguracionService.actual().getHoraCheckIn());
        hrSalida.setHora(ConfiguracionService.actual().getHoraCheckOut());

        cmbEstado.setValue("Confirmada");
        actualizarBotones(null);

        lblMensaje.setText("");
    }

    // Devuelve el elemento de la lista con el mismo id (para que quede seleccionado en el ComboBox)
    private static <T> T buscarPorId(ComboBuscable<T> buscador, T valor,
                                     java.util.function.Function<T, Long> id) {
        if (valor == null) return null;
        Long buscado = id.apply(valor);
        return buscador.getDatos().stream()
                .filter(item -> buscado != null && buscado.equals(id.apply(item)))
                .findFirst()
                .orElse(valor);
    }

    private static String formatear(LocalDateTime fechaHora) {
        return fechaHora == null ? "" : fechaHora.format(FECHA_HORA);
    }

    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje);
        Notificacion.exito(tablaReservas, mensaje);
    }

    // Activa solo las acciones que tienen sentido para el estado de la reserva elegida
    private void actualizarBotones(Reserva r) {
        boolean confirmada = r != null && Reserva.CONFIRMADA.equals(r.getEstado());
        boolean activa = r != null && r.esActiva();
        btnCheckIn.setDisable(r != null && !confirmada);
        btnFinalizar.setDisable(r != null && !activa);
        btnCancelar.setDisable(r != null && !confirmada);
        btnActualizar.setDisable(r != null && !confirmada);
        btnCuenta.setDisable(r == null);

        if (r == null) {
            lblEstadia.setText("");
            return;
        }
        StringBuilder texto = new StringBuilder();
        if (r.getLlegadaReal() != null) texto.append("Llegó: ").append(formatear(r.getLlegadaReal()));
        if (r.getSalidaReal() != null) {
            if (texto.length() > 0) texto.append("   ·   ");
            texto.append("Salió: ").append(formatear(r.getSalidaReal()));
        }
        if (texto.length() == 0 && confirmada) texto.append("Pendiente de check-in");
        lblEstadia.setText(texto.toString());
    }

    // Texto corto de una reserva para los diálogos de confirmación
    private static String describir(Reserva r) {
        return r.getHuesped().getNombre() + " " + r.getHuesped().getApellido()
                + " · Hab. " + r.getHabitacion().getNumero()
                + "\n" + formatear(r.getEntrada()) + "  →  " + formatear(r.getSalida());
    }

    /** Abre el formulario con una habitación ya elegida (desde el mapa del panel de inicio). */
    public void preseleccionarHabitacion(Habitacion habitacion) {
        preseleccionar(habitacion, null);
    }

    /** Abre el formulario con habitación y fecha de entrada ya elegidas (desde el calendario). */
    public void preseleccionar(Habitacion habitacion, LocalDate entrada) {
        limpiarFormulario();
        if (entrada != null) {
            dpFechaEntrada.setValue(entrada);
            dpFechaSalida.setValue(entrada.plusDays(1));
        }
        buscadorHabitacion.seleccionar(buscarPorId(buscadorHabitacion, habitacion, Habitacion::getIdHabitacion));
        mostrarMensaje("Habitación " + habitacion.getNumero() + " seleccionada: elija el huésped y las fechas");
        javafx.application.Platform.runLater(() -> cmbHuesped.getEditor().requestFocus());
    }

    /** Selecciona en la tabla la reserva indicada (desde "Próximas llegadas"). */
    public void seleccionarReserva(Long idReserva) {
        for (Reserva r : tablaReservas.getItems()) {
            if (r.getIdReserva().equals(idReserva)) {
                tablaReservas.getSelectionModel().select(r);
                tablaReservas.scrollTo(r);
                return;
            }
        }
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

    /** Abre la cuenta (cargos, impuestos y pagos) de la reserva seleccionada. */
    @FXML
    public void Cuenta() {
        if (seleccionada == null) {
            mostrarError(new IllegalArgumentException("Seleccione una reserva"));
            return;
        }
        Long id = seleccionada.getIdReserva();
        try {
            CuentaController.abrir(tablaReservas.getScene().getWindow(), id, () -> {
                cargarDatos();
                seleccionarReserva(id);
            });
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    // Exporta lo que muestra la tabla a un archivo CSV para Excel
    @FXML
    public void Exportar() {
        ExportadorCsv.exportar(tablaReservas, "Reservas");
    }
}
