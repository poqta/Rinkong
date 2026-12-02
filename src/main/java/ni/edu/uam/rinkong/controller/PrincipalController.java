package ni.edu.uam.rinkong.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import ni.edu.uam.rinkong.PrincipalApplication;
import ni.edu.uam.rinkong.componentes.Animaciones;
import ni.edu.uam.rinkong.componentes.Tema;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.HuespedService;
import ni.edu.uam.rinkong.service.ReservaService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Ventana principal de Rinkong.
 *
 * - Menú lateral: cada módulo se abre DENTRO de la misma ventana (sin ventanas sueltas).
 * - Panel de inicio: ocupación del día, llegadas y salidas, mapa de habitaciones
 *   y próximas llegadas, con accesos rápidos a las tareas de recepción.
 */
public class PrincipalController {

    private static final Locale ES = Locale.forLanguageTag("es");
    private static final DateTimeFormatter FECHA_LARGA = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", ES);
    private static final DateTimeFormatter DIA_CORTO = DateTimeFormatter.ofPattern("EEE d MMM", ES);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final int MAX_LLEGADAS = 6;

    // Estados del mapa de habitaciones
    private static final String DISPONIBLE = "Disponible";
    private static final String OCUPADA = "Ocupada";
    private static final String MANTENIMIENTO = "Mantenimiento";

    @FXML
    private Button btnInicio;
    @FXML
    private Button btnHabitaciones;
    @FXML
    private Button btnHuespedes;
    @FXML
    private Button btnReservas;
    @FXML
    private Button btnReportes;
    @FXML
    private Button btnOfertas;
    @FXML
    private ToggleButton tglModoOscuro;
    @FXML
    private Region icoTema;

    @FXML
    private StackPane contenedor;
    @FXML
    private ScrollPane panelInicio;

    @FXML
    private Label lblFecha;
    @FXML
    private Label lblSaludo;
    @FXML
    private Label lblOcupacion;
    @FXML
    private Label lblOcupacionNota;
    @FXML
    private ProgressBar pbOcupacion;
    @FXML
    private Label lblLlegadas;
    @FXML
    private Label lblLlegadasNota;
    @FXML
    private Label lblSalidas;
    @FXML
    private Label lblSalidasNota;
    @FXML
    private Label lblReservas;
    @FXML
    private Label lblHuespedes;
    @FXML
    private Label lblEstadoSistema;

    @FXML
    private ToggleGroup grupoFiltro;
    @FXML
    private ToggleButton tglTodas;
    @FXML
    private ToggleButton tglDisponibles;
    @FXML
    private ToggleButton tglOcupadas;
    @FXML
    private ToggleButton tglMantenimiento;
    @FXML
    private Label lblLeyendaDisponibles;
    @FXML
    private Label lblLeyendaOcupadas;
    @FXML
    private Label lblLeyendaMantenimiento;
    @FXML
    private FlowPane flowHabitaciones;
    @FXML
    private VBox listaLlegadas;

    // Permiten utilizar los métodos de los Service para consultar la información
    private final HabitacionService habitacionService = new HabitacionService();
    private final HuespedService huespedService = new HuespedService();
    private final ReservaService reservaService = new ReservaService();

    // Mosaicos del mapa con el estado calculado de cada uno (para filtrar sin consultar de nuevo)
    private final Map<Node, String> estadoPorMosaico = new HashMap<>();

    @FXML
    public void initialize() {
        // El botón queda enlazado con el tema: al pulsarlo cambian todas las ventanas abiertas
        tglModoOscuro.selectedProperty().bindBidirectional(Tema.modoOscuroProperty());
        tglModoOscuro.selectedProperty().addListener((obs, a, oscuro) -> actualizarBotonTema(oscuro));
        actualizarBotonTema(tglModoOscuro.isSelected());

        // Siempre queda un filtro elegido en el mapa
        grupoFiltro.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                antes.setSelected(true);
            } else {
                aplicarFiltroMapa();
            }
        });

        marcarActivo(btnInicio);
        Platform.runLater(this::cargarEstadisticas);
    }

    // ================================================================ NAVEGACIÓN

    @FXML
    public void Inicio() {
        contenedor.getChildren().setAll(panelInicio);
        marcarActivo(btnInicio);
        Animaciones.aparecer(panelInicio);
        cargarEstadisticas();
    }

    @FXML
    public void Habitaciones() {
        mostrarModulo("habitacion-view.fxml", btnHabitaciones, null);
    }

    @FXML
    public void Huespedes() {
        mostrarModulo("huesped-view.fxml", btnHuespedes, null);
    }

    @FXML
    public void Reservas() {
        mostrarModulo("reserva-view.fxml", btnReservas, null);
    }

    @FXML
    public void Reportes() {
        mostrarModulo("reporte-view.fxml", btnReportes, null);
    }

    @FXML
    public void Ofertas() {
        mostrarModulo("oferta-view.fxml", btnOfertas, null);
    }

    /**
     * Carga el FXML del módulo y lo muestra en el área de contenido.
     * Se vuelve a cargar cada vez para que siempre muestre los datos actuales.
     */
    private <C> void mostrarModulo(String archivoFXML, Button boton, Consumer<C> alAbrir) {
        try {
            FXMLLoader loader = new FXMLLoader(PrincipalApplication.class.getResource(archivoFXML));
            Parent modulo = loader.load();
            contenedor.getChildren().setAll(modulo);
            marcarActivo(boton);
            Animaciones.aparecer(modulo);

            if (alAbrir != null) {
                C controlador = loader.getController();
                alAbrir.accept(controlador);
            }
        } catch (IOException e) {
            mostrarError("No se pudo abrir el módulo: " + e.getMessage());
        } catch (RuntimeException e) {
            mostrarError("Error al cargar el módulo: " + e.getMessage());
        }
    }

    // Resalta en el menú el módulo que está abierto
    private void marcarActivo(Button activo) {
        for (Button b : List.of(btnInicio, btnHabitaciones, btnHuespedes, btnReservas, btnReportes, btnOfertas)) {
            b.getStyleClass().remove("activo");
        }
        activo.getStyleClass().add("activo");
    }

    private void actualizarBotonTema(boolean oscuro) {
        tglModoOscuro.setText(oscuro ? "Modo claro" : "Modo oscuro");
        icoTema.getStyleClass().removeAll("icono-luna", "icono-sol");
        icoTema.getStyleClass().add(oscuro ? "icono-sol" : "icono-luna");
    }

    // ================================================================ PANEL DE INICIO

    // Consulta PostgreSQL y actualiza los indicadores, el mapa y las llegadas
    private void cargarEstadisticas() {
        LocalDate hoy = LocalDate.now();
        lblFecha.setText(capitalizar(hoy.format(FECHA_LARGA)).toUpperCase(ES));
        lblSaludo.setText(saludo());

        try {
            List<Habitacion> habitaciones = habitacionService.listar();
            List<Reserva> reservas = reservaService.listar();
            int totalHuespedes = huespedService.listar().size();

            List<Reserva> confirmadas = reservas.stream()
                    .filter(r -> "Confirmada".equals(r.getEstado()))
                    .toList();

            // Habitaciones con un huésped alojado hoy (entró y todavía no sale)
            Set<Long> ocupadasHoy = confirmadas.stream()
                    .filter(r -> !r.getFechaEntrada().isAfter(hoy) && r.getFechaSalida().isAfter(hoy))
                    .map(r -> r.getHabitacion().getIdHabitacion())
                    .collect(Collectors.toSet());

            long llegadasHoy = confirmadas.stream().filter(r -> r.getFechaEntrada().equals(hoy)).count();
            long salidasHoy = confirmadas.stream().filter(r -> r.getFechaSalida().equals(hoy)).count();

            // Calcula el estado de cada habitación para el mapa
            Map<Long, String> estados = new HashMap<>();
            for (Habitacion h : habitaciones) {
                String estado;
                if (MANTENIMIENTO.equals(h.getEstado())) {
                    estado = MANTENIMIENTO;
                } else if (ocupadasHoy.contains(h.getIdHabitacion()) || OCUPADA.equals(h.getEstado())) {
                    estado = OCUPADA;
                } else {
                    estado = DISPONIBLE;
                }
                estados.put(h.getIdHabitacion(), estado);
            }
            long ocupadas = estados.values().stream().filter(OCUPADA::equals).count();
            long mantenimiento = estados.values().stream().filter(MANTENIMIENTO::equals).count();
            long operativas = habitaciones.size() - mantenimiento;

            // Indicadores
            double porcentaje = operativas == 0 ? 0 : (double) ocupadas / operativas;
            lblOcupacion.setText(Math.round(porcentaje * 100) + " %");
            pbOcupacion.setProgress(porcentaje);
            lblOcupacionNota.setText(ocupadas + " de " + operativas + " habitaciones operativas");
            lblLlegadas.setText(String.valueOf(llegadasHoy));
            lblLlegadasNota.setText(llegadasHoy == 1 ? "Check-in programado" : "Check-in programados");
            lblSalidas.setText(String.valueOf(salidasHoy));
            lblSalidasNota.setText(salidasHoy == 1 ? "Check-out programado" : "Check-out programados");
            lblReservas.setText(String.valueOf(confirmadas.size()));
            lblHuespedes.setText(totalHuespedes + " huéspedes registrados");
            lblEstadoSistema.setText("Base de datos conectada");

            construirMapa(habitaciones, estados, confirmadas, hoy);
            construirLlegadas(confirmadas, hoy);

        } catch (RuntimeException e) {
            lblEstadoSistema.setText("Sin conexión a la base de datos");
            mostrarError("No se pudieron cargar los datos: " + e.getMessage());
        }
    }

    // Dibuja un mosaico por habitación, coloreado según su estado de hoy
    private void construirMapa(List<Habitacion> habitaciones, Map<Long, String> estados,
                               List<Reserva> confirmadas, LocalDate hoy) {
        flowHabitaciones.getChildren().clear();
        estadoPorMosaico.clear();

        List<Habitacion> ordenadas = new ArrayList<>(habitaciones);
        ordenadas.sort(Comparator.comparing(Habitacion::getNumero));

        for (Habitacion h : ordenadas) {
            String estado = estados.get(h.getIdHabitacion());

            Label numero = new Label(h.getNumero());
            numero.getStyleClass().add("tile-numero");
            Label tipo = new Label(h.getTipo());
            tipo.getStyleClass().add("tile-tipo");
            Label lblEstado = new Label(estado);
            lblEstado.getStyleClass().add("tile-estado");

            VBox mosaico = new VBox(1, numero, tipo, lblEstado);
            mosaico.getStyleClass().addAll("habitacion-tile", "tile-" + estado.toLowerCase());
            Tooltip.install(mosaico, crearTooltip(h, estado, confirmadas, hoy));
            Animaciones.crecerAlPasar(mosaico);

            // Clic: abre Reservas con la habitación ya elegida
            mosaico.setOnMouseClicked(e -> mostrarModulo("reserva-view.fxml", btnReservas,
                    (ReservaController c) -> c.preseleccionarHabitacion(h)));

            estadoPorMosaico.put(mosaico, estado);
            flowHabitaciones.getChildren().add(mosaico);
        }

        long disp = estadoPorMosaico.values().stream().filter(DISPONIBLE::equals).count();
        long ocup = estadoPorMosaico.values().stream().filter(OCUPADA::equals).count();
        long mant = estadoPorMosaico.values().stream().filter(MANTENIMIENTO::equals).count();
        lblLeyendaDisponibles.setText("Disponibles (" + disp + ")");
        lblLeyendaOcupadas.setText("Ocupadas (" + ocup + ")");
        lblLeyendaMantenimiento.setText("Mantenimiento (" + mant + ")");

        aplicarFiltroMapa();
    }

    // Texto que aparece al pasar el mouse sobre una habitación
    private Tooltip crearTooltip(Habitacion h, String estado, List<Reserva> confirmadas, LocalDate hoy) {
        StringBuilder texto = new StringBuilder("Habitación " + h.getNumero() + " · " + h.getTipo()
                + "\n$" + h.getPrecioNoche() + " por noche · " + estado);

        List<Reserva> deLaHabitacion = confirmadas.stream()
                .filter(r -> r.getHabitacion().getIdHabitacion().equals(h.getIdHabitacion()))
                .filter(r -> r.getFechaSalida().isAfter(hoy) || r.getFechaSalida().equals(hoy))
                .sorted(Comparator.comparing(Reserva::getEntrada))
                .toList();

        deLaHabitacion.stream()
                .filter(r -> !r.getFechaEntrada().isAfter(hoy))
                .findFirst()
                .ifPresent(r -> texto.append("\nHuésped: ").append(nombre(r))
                        .append(" (sale ").append(r.getSalida().format(FECHA_HORA)).append(")"));
        deLaHabitacion.stream()
                .filter(r -> r.getFechaEntrada().isAfter(hoy))
                .findFirst()
                .ifPresent(r -> texto.append("\nPróxima llegada: ").append(r.getEntrada().format(FECHA_HORA)));

        texto.append("\n\nClic para reservar");
        Tooltip tooltip = new Tooltip(texto.toString());
        tooltip.setShowDelay(Duration.millis(250));
        return tooltip;
    }

    private void aplicarFiltroMapa() {
        String filtro = null;
        if (tglDisponibles.isSelected()) filtro = DISPONIBLE;
        if (tglOcupadas.isSelected()) filtro = OCUPADA;
        if (tglMantenimiento.isSelected()) filtro = MANTENIMIENTO;

        for (Map.Entry<Node, String> e : estadoPorMosaico.entrySet()) {
            boolean visible = filtro == null || filtro.equals(e.getValue());
            e.getKey().setVisible(visible);
            e.getKey().setManaged(visible);
        }
    }

    // Lista de las próximas reservas confirmadas que llegan (de hoy en adelante)
    private void construirLlegadas(List<Reserva> confirmadas, LocalDate hoy) {
        listaLlegadas.getChildren().clear();

        List<Reserva> proximas = confirmadas.stream()
                .filter(r -> !r.getFechaEntrada().isBefore(hoy))
                .sorted(Comparator.comparing(Reserva::getEntrada))
                .limit(MAX_LLEGADAS)
                .toList();

        if (proximas.isEmpty()) {
            Label vacio = new Label("No hay llegadas programadas");
            vacio.getStyleClass().add("vacio");
            listaLlegadas.getChildren().add(vacio);
            return;
        }

        for (Reserva r : proximas) {
            Label avatar = new Label(iniciales(r));
            avatar.getStyleClass().add("avatar");

            Label lblNombre = new Label(nombre(r));
            lblNombre.getStyleClass().add("llegada-nombre");
            long noches = ChronoUnit.DAYS.between(r.getFechaEntrada(), r.getFechaSalida());
            Label detalle = new Label("Hab. " + r.getHabitacion().getNumero() + " · "
                    + r.getHabitacion().getTipo() + " · " + noches + (noches == 1 ? " noche" : " noches"));
            detalle.getStyleClass().add("llegada-detalle");
            VBox textos = new VBox(1, lblNombre, detalle);
            HBox.setHgrow(textos, Priority.ALWAYS);

            Label cuando = new Label(diaRelativo(r.getFechaEntrada(), hoy));
            cuando.getStyleClass().add("llegada-cuando");
            Label hora = new Label(r.getHoraEntrada().format(HORA));
            hora.getStyleClass().add("llegada-hora");
            VBox derecha = new VBox(1, cuando, hora);
            derecha.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

            HBox fila = new HBox(10, avatar, textos, derecha);
            fila.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            fila.getStyleClass().add("llegada-fila");
            Tooltip.install(fila, new Tooltip("Abrir la reserva #" + r.getIdReserva()));

            // Clic: abre Reservas con esa reserva seleccionada
            Long id = r.getIdReserva();
            fila.setOnMouseClicked(e -> mostrarModulo("reserva-view.fxml", btnReservas,
                    (ReservaController c) -> c.seleccionarReserva(id)));

            listaLlegadas.getChildren().add(fila);
        }
    }

    // ================================================================ AUXILIARES

    private static String saludo() {
        int hora = LocalTime.now().getHour();
        if (hora < 12) return "Buenos días";
        if (hora < 19) return "Buenas tardes";
        return "Buenas noches";
    }

    private static String diaRelativo(LocalDate fecha, LocalDate hoy) {
        if (fecha.equals(hoy)) return "Hoy";
        if (fecha.equals(hoy.plusDays(1))) return "Mañana";
        return capitalizar(fecha.format(DIA_CORTO).replace(".", ""));
    }

    private static String nombre(Reserva r) {
        return r.getHuesped().getNombre() + " " + r.getHuesped().getApellido();
    }

    private static String iniciales(Reserva r) {
        String n = r.getHuesped().getNombre();
        String a = r.getHuesped().getApellido();
        return ((n == null || n.isBlank() ? "" : n.substring(0, 1))
                + (a == null || a.isBlank() ? "" : a.substring(0, 1))).toUpperCase(ES);
    }

    private static String capitalizar(String texto) {
        return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    // Muestra una alerta cuando ocurre un error al cargar datos o un módulo
    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        Platform.runLater(alert::showAndWait);
    }
}
