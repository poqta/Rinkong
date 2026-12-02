package ni.edu.uam.rinkong.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.ReservaService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Calendario de disponibilidad: una fila por habitación y una columna por día.
 * Cada reserva se dibuja como una barra que va de la tarde del día de entrada
 * a la mañana del día de salida, como en los sistemas de hotel.
 */
public class CalendarioController {

    private static final Locale ES = Locale.forLanguageTag("es");
    private static final DateTimeFormatter DIA_SEMANA = DateTimeFormatter.ofPattern("EEE", ES);
    private static final DateTimeFormatter RANGO = DateTimeFormatter.ofPattern("d 'de' MMMM yyyy", ES);
    private static final DateTimeFormatter CORTA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private static final double ANCHO_NOMBRES = 150;
    private static final double ALTO_CABECERA = 50;
    private static final double ALTO_FILA = 44;
    private static final double ANCHO_MINIMO_DIA = 28;

    @FXML
    private ToggleGroup grupoDias;
    @FXML
    private ToggleButton tgl14;
    @FXML
    private ToggleButton tgl30;
    @FXML
    private CheckBox chkCanceladas;
    @FXML
    private Label lblRango;
    @FXML
    private ScrollPane desplazamiento;
    @FXML
    private Pane lienzo;

    private final ReservaService reservaService = new ReservaService();
    private final HabitacionService habitacionService = new HabitacionService();

    private List<Habitacion> habitaciones = List.of();
    private List<Reserva> reservas = List.of();

    // Primer día visible (empieza un día antes de hoy para ver quién sale hoy)
    private LocalDate inicio = LocalDate.now().minusDays(1);

    @FXML
    public void initialize() {
        try {
            habitaciones = new ArrayList<>(habitacionService.listar());
            habitaciones.sort(Comparator.comparing(Habitacion::getNumero));
            reservas = reservaService.listar();
        } catch (RuntimeException e) {
            mostrarError("No se pudieron cargar las reservas: " + e.getMessage());
        }

        // Siempre queda elegida una opción de días
        grupoDias.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) antes.setSelected(true);
            else dibujar();
        });
        chkCanceladas.selectedProperty().addListener((obs, a, b) -> dibujar());

        // Se vuelve a dibujar al cambiar el ancho para que los días ocupen todo el espacio
        desplazamiento.viewportBoundsProperty().addListener((obs, antes, ahora) -> {
            if (antes == null || Math.abs(antes.getWidth() - ahora.getWidth()) > 1) dibujar();
        });
        Platform.runLater(this::dibujar);
    }

    @FXML
    public void Anterior() {
        inicio = inicio.minusDays(7);
        dibujar();
    }

    @FXML
    public void Siguiente() {
        inicio = inicio.plusDays(7);
        dibujar();
    }

    @FXML
    public void Hoy() {
        inicio = LocalDate.now().minusDays(1);
        dibujar();
    }

    private int dias() {
        return tgl30.isSelected() ? 30 : 14;
    }

    // ================================================================ DIBUJO

    private void dibujar() {
        int dias = dias();
        LocalDate fin = inicio.plusDays(dias - 1);
        lblRango.setText(capitalizar(inicio.format(RANGO)) + "  –  " + fin.format(RANGO));

        double disponible = desplazamiento.getViewportBounds() == null ? 0 : desplazamiento.getViewportBounds().getWidth();
        if (disponible <= 0) disponible = 900;
        double anchoDia = Math.max(ANCHO_MINIMO_DIA, Math.floor((disponible - ANCHO_NOMBRES) / dias));
        double ancho = ANCHO_NOMBRES + anchoDia * dias;
        double alto = ALTO_CABECERA + ALTO_FILA * habitaciones.size();

        lienzo.getChildren().clear();
        lienzo.setPrefSize(ancho, alto);
        lienzo.setMinHeight(alto);
        LocalDate hoy = LocalDate.now();

        // Cabecera de días
        for (int d = 0; d < dias; d++) {
            LocalDate fecha = inicio.plusDays(d);
            String nombreDia = capitalizar(fecha.format(DIA_SEMANA).replace(".", ""));
            Label semana = new Label(nombreDia.substring(0, Math.min(3, nombreDia.length())));
            semana.getStyleClass().add("cal-dia-semana");
            Label numero = new Label(String.valueOf(fecha.getDayOfMonth()));
            numero.getStyleClass().add(fecha.equals(hoy) ? "cal-dia-hoy" : "cal-dia-numero");
            VBox cabecera = new VBox(2, semana, numero);
            cabecera.setAlignment(Pos.CENTER);
            cabecera.getStyleClass().add("cal-cabecera");
            if (esFinDeSemana(fecha)) cabecera.getStyleClass().add("cal-finde");
            ubicar(cabecera, ANCHO_NOMBRES + d * anchoDia, 0, anchoDia, ALTO_CABECERA);
        }

        // Filas: nombre de la habitación y celdas de cada día
        for (int f = 0; f < habitaciones.size(); f++) {
            Habitacion h = habitaciones.get(f);
            double y = ALTO_CABECERA + f * ALTO_FILA;
            boolean mantenimiento = "Mantenimiento".equals(h.getEstado());

            Label num = new Label("Hab. " + h.getNumero());
            num.getStyleClass().add("cal-hab-numero");
            Label tipo = new Label(mantenimiento ? h.getTipo() + " · Mantenimiento" : h.getTipo());
            tipo.getStyleClass().add("cal-hab-tipo");
            VBox nombre = new VBox(0, num, tipo);
            nombre.setAlignment(Pos.CENTER_LEFT);
            nombre.getStyleClass().add("cal-nombre");
            ubicar(nombre, 0, y, ANCHO_NOMBRES, ALTO_FILA);

            for (int d = 0; d < dias; d++) {
                LocalDate fecha = inicio.plusDays(d);
                Region celda = new Region();
                celda.getStyleClass().add("cal-celda");
                if (esFinDeSemana(fecha)) celda.getStyleClass().add("cal-finde");
                if (fecha.equals(hoy)) celda.getStyleClass().add("cal-celda-hoy");
                if (mantenimiento) {
                    celda.getStyleClass().add("cal-celda-bloqueada");
                } else if (!fecha.isBefore(hoy)) {
                    // Clic en un día libre: abre Reservas con la habitación y la fecha
                    celda.getStyleClass().add("cal-celda-libre");
                    Tooltip.install(celda, tooltip("Reservar Hab. " + h.getNumero() + " desde el "
                            + fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
                    celda.setOnMouseClicked(e -> PrincipalController.nuevaReservaDesdeCalendario(h, fecha));
                }
                ubicar(celda, ANCHO_NOMBRES + d * anchoDia, y, anchoDia, ALTO_FILA);
            }
        }

        // Línea vertical en el día de hoy
        long hoyIndice = ChronoUnit.DAYS.between(inicio, hoy);
        if (hoyIndice >= 0 && hoyIndice < dias) {
            Region linea = new Region();
            linea.getStyleClass().add("cal-linea-hoy");
            ubicar(linea, ANCHO_NOMBRES + (hoyIndice + 0.5) * anchoDia - 1, ALTO_CABECERA, 2, alto - ALTO_CABECERA);
            linea.setMouseTransparent(true);
        }

        // Reservas como barras
        for (Reserva r : reservas) {
            if (Reserva.CANCELADA.equals(r.getEstado()) && !chkCanceladas.isSelected()) continue;
            int fila = filaDe(r.getHabitacion().getIdHabitacion());
            if (fila < 0) continue;
            if (!r.getFechaSalida().isAfter(inicio) || r.getFechaEntrada().isAfter(fin)) continue;

            // La barra empieza a mitad del día de entrada y termina a mitad del día de salida
            double x1 = ANCHO_NOMBRES + (ChronoUnit.DAYS.between(inicio, r.getFechaEntrada()) + 0.5) * anchoDia;
            double x2 = ANCHO_NOMBRES + (ChronoUnit.DAYS.between(inicio, r.getFechaSalida()) + 0.5) * anchoDia;
            boolean cortadaIzq = x1 < ANCHO_NOMBRES;
            boolean cortadaDer = x2 > ancho;
            x1 = Math.max(ANCHO_NOMBRES + 2, x1);
            x2 = Math.min(ancho - 2, x2);
            if (x2 - x1 < 6) continue;

            Label texto = new Label(r.getHuesped().getNombre() + " " + r.getHuesped().getApellido());
            texto.getStyleClass().add("cal-reserva-texto");
            HBox barra = new HBox(texto);
            barra.setAlignment(Pos.CENTER_LEFT);
            barra.getStyleClass().addAll("cal-reserva", Insignias.claseDe(r.getEstado()).replace("badge-", "cal-"));
            if (cortadaIzq) barra.getStyleClass().add("cal-cortada-izq");
            if (cortadaDer) barra.getStyleClass().add("cal-cortada-der");
            Tooltip.install(barra, tooltip(textoReserva(r)));
            Long id = r.getIdReserva();
            barra.setOnMouseClicked(e -> PrincipalController.abrirReservaDesdeCalendario(id));
            ubicar(barra, x1, ALTO_CABECERA + fila * ALTO_FILA + 7, x2 - x1, ALTO_FILA - 14);
        }
    }

    private void ubicar(Region nodo, double x, double y, double ancho, double alto) {
        nodo.setLayoutX(x);
        nodo.setLayoutY(y);
        nodo.setPrefSize(ancho, alto);
        nodo.resize(ancho, alto);
        lienzo.getChildren().add(nodo);
    }

    private int filaDe(Long idHabitacion) {
        for (int i = 0; i < habitaciones.size(); i++) {
            if (habitaciones.get(i).getIdHabitacion().equals(idHabitacion)) return i;
        }
        return -1;
    }

    private static String textoReserva(Reserva r) {
        long noches = ChronoUnit.DAYS.between(r.getFechaEntrada(), r.getFechaSalida());
        StringBuilder t = new StringBuilder("Reserva #" + r.getIdReserva() + " · " + r.getEstado()
                + "\n" + r.getHuesped().getNombre() + " " + r.getHuesped().getApellido()
                + "\nHab. " + r.getHabitacion().getNumero() + " · " + noches + (noches == 1 ? " noche" : " noches")
                + "\nEntrada: " + r.getEntrada().format(CORTA) + "   Salida: " + r.getSalida().format(CORTA));
        if (r.getLlegadaReal() != null) t.append("\nLlegó: ").append(r.getLlegadaReal().format(CORTA));
        if (r.getSalidaReal() != null) t.append("\nSalió: ").append(r.getSalidaReal().format(CORTA));
        return t.append("\n\nClic para abrir la reserva").toString();
    }

    private static Tooltip tooltip(String texto) {
        Tooltip t = new Tooltip(texto);
        t.setShowDelay(Duration.millis(200));
        return t;
    }

    private static boolean esFinDeSemana(LocalDate fecha) {
        return fecha.getDayOfWeek() == DayOfWeek.SATURDAY || fecha.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private static String capitalizar(String texto) {
        return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        Platform.runLater(alert::showAndWait);
    }
}
