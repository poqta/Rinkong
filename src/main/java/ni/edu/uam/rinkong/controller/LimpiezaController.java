package ni.edu.uam.rinkong.controller;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.componentes.Notificacion;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.ReservaService;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Limpieza de habitaciones (housekeeping): qué habitaciones están sucias, en limpieza o limpias,
 * con prioridad para las que reciben huéspedes hoy.
 */
public class LimpiezaController {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");

    @FXML
    private Label lblPrioritarias;
    @FXML
    private Label lblSucias;
    @FXML
    private Label lblEnLimpieza;
    @FXML
    private Label lblLimpias;
    @FXML
    private ToggleGroup grupoFiltro;
    @FXML
    private ToggleButton tglPendientes;
    @FXML
    private ToggleButton tglTodas;
    @FXML
    private ToggleButton tglLimpias;
    @FXML
    private FlowPane flowHabitaciones;

    private final HabitacionService habitacionService = new HabitacionService();
    private final ReservaService reservaService = new ReservaService();

    private List<Habitacion> habitaciones = List.of();
    private List<Reserva> activas = List.of();

    @FXML
    public void initialize() {
        grupoFiltro.selectedToggleProperty().addListener((o, antes, ahora) -> {
            if (ahora == null) antes.setSelected(true);
            else dibujar();
        });
        Recargar();
    }

    @FXML
    public void Recargar() {
        try {
            habitaciones = habitacionService.listar();
            activas = reservaService.listar().stream().filter(Reserva::esActiva).toList();
        } catch (RuntimeException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, "No se pudieron cargar las habitaciones: " + e.getMessage());
            a.setHeaderText(null);
            a.showAndWait();
        }
        dibujar();
    }

    private void dibujar() {
        LocalDate hoy = LocalDate.now();
        long sucias = habitaciones.stream().filter(h -> Habitacion.SUCIA.equals(h.getEstadoLimpieza())).count();
        long enLimpieza = habitaciones.stream().filter(h -> Habitacion.EN_LIMPIEZA.equals(h.getEstadoLimpieza())).count();
        long limpias = habitaciones.stream().filter(h -> Habitacion.LIMPIA.equals(h.getEstadoLimpieza())).count();
        long prioritarias = habitaciones.stream().filter(h -> prioritaria(h, hoy)).count();
        lblSucias.setText(String.valueOf(sucias));
        lblEnLimpieza.setText(String.valueOf(enLimpieza));
        lblLimpias.setText(String.valueOf(limpias));
        lblPrioritarias.setText(String.valueOf(prioritarias));

        List<Habitacion> visibles = new ArrayList<>(habitaciones.stream().filter(h -> {
            if (tglTodas.isSelected()) return true;
            boolean limpia = Habitacion.LIMPIA.equals(h.getEstadoLimpieza());
            return tglLimpias.isSelected() == limpia;
        }).toList());
        // Primero las prioritarias, luego sucias, en limpieza y limpias
        visibles.sort(Comparator.<Habitacion>comparingInt(h -> prioritaria(h, hoy) ? 0 : 1)
                .thenComparingInt(h -> orden(h.getEstadoLimpieza()))
                .thenComparing(Habitacion::getNumero));

        flowHabitaciones.getChildren().clear();
        for (Habitacion h : visibles) {
            flowHabitaciones.getChildren().add(tarjeta(h, hoy));
        }
        if (visibles.isEmpty()) {
            Label vacio = new Label(tglLimpias.isSelected() ? "No hay habitaciones limpias"
                    : "¡Todo limpio! No hay habitaciones pendientes");
            vacio.getStyleClass().add("vacio");
            flowHabitaciones.getChildren().add(vacio);
        }
    }

    private VBox tarjeta(Habitacion h, LocalDate hoy) {
        Label numero = new Label("Hab. " + h.getNumero());
        numero.getStyleClass().add("tile-numero");
        Label estado = new Label(h.getEstadoLimpieza());
        estado.getStyleClass().addAll("badge", Insignias.claseDe(h.getEstadoLimpieza()));
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox arriba = new HBox(8, numero, espacio, estado);
        arriba.setAlignment(Pos.CENTER_LEFT);

        Label tipo = new Label(h.getTipo() + ("Mantenimiento".equals(h.getEstado()) ? " · En mantenimiento" : ""));
        tipo.getStyleClass().add("tile-tipo");
        Label ocupacion = new Label(ocupacion(h, hoy));
        ocupacion.getStyleClass().add("texto-leyenda");
        ocupacion.setWrapText(true);

        VBox tarjeta = new VBox(6, arriba, tipo, ocupacion);
        tarjeta.getStyleClass().addAll("limpieza-tarjeta", "limpieza-" + Insignias.claseDe(h.getEstadoLimpieza()).replace("badge-", ""));
        tarjeta.setPrefWidth(236);

        if (prioritaria(h, hoy)) {
            Label prioridad = new Label("PRIORIDAD · llega un huésped hoy");
            prioridad.getStyleClass().add("limpieza-prioridad");
            tarjeta.getChildren().add(1, prioridad);
        }

        HBox botones = new HBox(8);
        switch (h.getEstadoLimpieza()) {
            case Habitacion.SUCIA -> botones.getChildren().addAll(
                    boton("Empezar limpieza", "boton-acento", h, Habitacion.EN_LIMPIEZA),
                    boton("Ya está limpia", "boton-exito", h, Habitacion.LIMPIA));
            case Habitacion.EN_LIMPIEZA -> botones.getChildren().add(
                    boton("Terminar", "boton-exito", h, Habitacion.LIMPIA));
            default -> botones.getChildren().add(
                    boton("Marcar sucia", "boton-secundario", h, Habitacion.SUCIA));
        }
        tarjeta.getChildren().add(botones);
        return tarjeta;
    }

    private Button boton(String texto, String estilo, Habitacion h, String nuevoEstado) {
        Button b = new Button(texto);
        if ("boton-secundario".equals(estilo)) {
            b.getStyleClass().add(estilo);
        } else {
            b.getStyleClass().addAll("boton", estilo);
            b.setStyle("-fx-pref-height: 32px;");
        }
        b.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(b, Priority.ALWAYS);
        b.setOnAction(e -> {
            try {
                habitacionService.cambiarLimpieza(h, nuevoEstado);
                Notificacion.exito(flowHabitaciones, "Hab. " + h.getNumero() + ": " + nuevoEstado);
                dibujar();
            } catch (RuntimeException ex) {
                Alert a = new Alert(Alert.AlertType.ERROR, ex.getMessage());
                a.setHeaderText(null);
                a.showAndWait();
            }
        });
        return b;
    }

    // Texto de ocupación: quién está o quién llega
    private String ocupacion(Habitacion h, LocalDate hoy) {
        Optional<Reserva> alojado = activas.stream()
                .filter(r -> r.getHabitacion().getIdHabitacion().equals(h.getIdHabitacion()))
                .filter(r -> !r.getFechaEntrada().isAfter(hoy) && r.getFechaSalida().isAfter(hoy))
                .findFirst();
        if (alojado.isPresent()) {
            Reserva r = alojado.get();
            return "Ocupada por " + r.getHuesped().getNombre() + " · sale " + r.getSalida().format(DIA) + " " + r.getSalida().format(HORA);
        }
        Optional<Reserva> proxima = proximaLlegada(h, hoy);
        if (proxima.isPresent()) {
            Reserva r = proxima.get();
            String cuando = r.getFechaEntrada().equals(hoy) ? "hoy" : r.getFechaEntrada().format(DIA);
            return "Libre · próxima llegada " + cuando + " " + r.getEntrada().format(HORA);
        }
        return "Libre · sin llegadas próximas";
    }

    private Optional<Reserva> proximaLlegada(Habitacion h, LocalDate hoy) {
        return activas.stream()
                .filter(r -> r.getHabitacion().getIdHabitacion().equals(h.getIdHabitacion()))
                .filter(r -> Reserva.CONFIRMADA.equals(r.getEstado()) && !r.getFechaEntrada().isBefore(hoy))
                .min(Comparator.comparing(Reserva::getEntrada));
    }

    private boolean prioritaria(Habitacion h, LocalDate hoy) {
        if (Habitacion.LIMPIA.equals(h.getEstadoLimpieza())) return false;
        return proximaLlegada(h, hoy).map(r -> r.getFechaEntrada().equals(hoy)).orElse(false);
    }

    private static int orden(String estado) {
        return switch (estado) {
            case Habitacion.SUCIA -> 0;
            case Habitacion.EN_LIMPIEZA -> 1;
            default -> 2;
        };
    }
}
