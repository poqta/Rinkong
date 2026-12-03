package ni.edu.uam.rinkong.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;

import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.service.EstadisticaService;
import ni.edu.uam.rinkong.service.EstadisticaService.Resumen;
import ni.edu.uam.rinkong.service.HabitacionService;
import ni.edu.uam.rinkong.service.ReservaService;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Módulo de estadísticas: indicadores del período y cuatro gráficos
 * (ingresos por mes, reservas por estado, ocupación diaria e ingresos por tipo).
 */
public class EstadisticaController {

    private static final Locale ES = Locale.forLanguageTag("es");
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMM yy", ES);
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DecimalFormat DINERO = new DecimalFormat("$#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat DINERO_CORTO = new DecimalFormat("$#,##0", DecimalFormatSymbols.getInstance(Locale.US));

    // Opciones del selector de período
    private static final String ULTIMOS_6 = "Últimos 6 meses";
    private static final String ULTIMOS_12 = "Últimos 12 meses";
    private static final String ESTE_ANIO = "Este año";

    @FXML
    private ComboBox<String> cmbPeriodo;
    @FXML
    private Label lblIngresos;
    @FXML
    private Label lblIngresosNota;
    @FXML
    private Label lblNoches;
    @FXML
    private Label lblReservasNota;
    @FXML
    private Label lblTarifa;
    @FXML
    private Label lblTarifaNota;
    @FXML
    private Label lblCancelacion;
    @FXML
    private Label lblOcupacionPromedio;
    @FXML
    private BarChart<String, Number> graficoIngresos;
    @FXML
    private PieChart graficoEstados;
    @FXML
    private AreaChart<Number, Number> graficoOcupacion;
    @FXML
    private NumberAxis ejeDias;
    @FXML
    private BarChart<Number, String> graficoTipos;

    private final ReservaService reservaService = new ReservaService();
    private final HabitacionService habitacionService = new HabitacionService();
    private final EstadisticaService estadisticas = new EstadisticaService();

    private List<Reserva> reservas = List.of();
    private List<Habitacion> habitaciones = List.of();

    @FXML
    public void initialize() {
        // Los gráficos no aceptan varias clases CSS separadas por coma en el FXML
        graficoOcupacion.getStyleClass().add("grafico-dorado");
        graficoTipos.getStyleClass().add("grafico-dorado");

        cmbPeriodo.setItems(FXCollections.observableArrayList(ULTIMOS_6, ULTIMOS_12, ESTE_ANIO));
        cmbPeriodo.setValue(ULTIMOS_6);
        cmbPeriodo.valueProperty().addListener((obs, a, b) -> actualizarPeriodo());

        try {
            reservas = reservaService.listar();
            habitaciones = habitacionService.listar();
        } catch (RuntimeException e) {
            mostrarError("No se pudieron cargar los datos: " + e.getMessage());
        }

        actualizarPeriodo();
        actualizarOcupacion();
    }

    // Recalcula los indicadores y gráficos que dependen del período elegido
    private void actualizarPeriodo() {
        YearMonth hasta = YearMonth.now();
        YearMonth desde = switch (cmbPeriodo.getValue()) {
            case ULTIMOS_12 -> hasta.minusMonths(11);
            case ESTE_ANIO -> YearMonth.of(hasta.getYear(), 1);
            default -> hasta.minusMonths(5);
        };
        List<Reserva> enPeriodo = estadisticas.enPeriodo(reservas, desde.atDay(1), hasta.atEndOfMonth());

        // Indicadores
        Resumen r = estadisticas.resumen(enPeriodo);
        lblIngresos.setText(DINERO_CORTO.format(r.ingresos()));
        lblIngresosNota.setText(ni.edu.uam.rinkong.service.Moneda.enCordobas(r.ingresos()) + " · sin impuestos");
        lblNoches.setText(String.valueOf(r.noches()));
        lblReservasNota.setText(r.reservas() + " reserva(s) en el período");
        lblTarifa.setText(DINERO.format(r.tarifaPromedio()));
        lblTarifaNota.setText(ni.edu.uam.rinkong.service.Moneda.enCordobas(r.tarifaPromedio()) + " por noche vendida");
        lblCancelacion.setText(Math.round(r.tasaCancelacion() * 100) + " %");

        // Ingresos por mes
        XYChart.Series<String, Number> serieMes = new XYChart.Series<>();
        for (Map.Entry<YearMonth, BigDecimal> e : estadisticas.ingresosPorMes(reservas, desde, hasta).entrySet()) {
            serieMes.getData().add(new XYChart.Data<>(capitalizar(e.getKey().format(MES).replace(".", "")), e.getValue()));
        }
        graficoIngresos.getData().setAll(List.of(serieMes));
        for (XYChart.Data<String, Number> d : serieMes.getData()) {
            ponerTooltip(d.getNode(), d.getXValue() + ": " + DINERO.format(d.getYValue()));
        }

        // Reservas por estado (siempre en el mismo orden para que cada estado conserve su color)
        graficoEstados.getData().clear();
        for (Map.Entry<String, Long> e : estadisticas.reservasPorEstado(enPeriodo).entrySet()) {
            PieChart.Data dato = new PieChart.Data(e.getKey() + " (" + e.getValue() + ")", e.getValue());
            graficoEstados.getData().add(dato);
            long total = Math.max(1, enPeriodo.size());
            ponerTooltip(dato.getNode(), e.getKey() + ": " + e.getValue() + " reserva(s) · "
                    + Math.round(e.getValue() * 100.0 / total) + " %");
        }

        // Ingresos por tipo de habitación (barras horizontales; el mayor queda arriba)
        XYChart.Series<Number, String> serieTipo = new XYChart.Series<>();
        List<Map.Entry<String, BigDecimal>> tipos = List.copyOf(estadisticas.ingresosPorTipo(enPeriodo).entrySet());
        for (int i = tipos.size() - 1; i >= 0; i--) {
            serieTipo.getData().add(new XYChart.Data<>(tipos.get(i).getValue(), tipos.get(i).getKey()));
        }
        graficoTipos.getData().setAll(List.of(serieTipo));
        for (XYChart.Data<Number, String> d : serieTipo.getData()) {
            ponerTooltip(d.getNode(), d.getYValue() + ": " + DINERO.format(d.getXValue()));
        }
    }

    // Ocupación diaria de los últimos 30 días (no depende del período)
    private void actualizarOcupacion() {
        LocalDate hoy = LocalDate.now();
        Map<LocalDate, Double> dias = estadisticas.ocupacionDiaria(reservas, habitaciones, hoy.minusDays(29), hoy);

        // Eje X numérico (día 0 a 29) que muestra la fecha: así no se amontonan 30 etiquetas
        LocalDate inicio = hoy.minusDays(29);
        ejeDias.setTickLabelFormatter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Number n) {
                return inicio.plusDays(n.longValue()).format(DIA);
            }

            @Override
            public Number fromString(String s) {
                return 0;
            }
        });

        XYChart.Series<Number, Number> serie = new XYChart.Series<>();
        double suma = 0;
        int i = 0;
        for (Map.Entry<LocalDate, Double> e : dias.entrySet()) {
            double porcentaje = Math.round(e.getValue() * 1000) / 10.0;
            serie.getData().add(new XYChart.Data<>(i++, porcentaje));
            suma += porcentaje;
        }
        graficoOcupacion.getData().setAll(List.of(serie));
        double promedio = dias.isEmpty() ? 0 : suma / dias.size();
        lblOcupacionPromedio.setText(String.format(ES, "Promedio del período: %.1f %% de habitaciones operativas ocupadas", promedio));
    }

    private static void ponerTooltip(Node nodo, String texto) {
        if (nodo == null) {
            return;
        }
        // El nodo puede crearse un instante después de agregar el dato
        Platform.runLater(() -> {
            Tooltip t = new Tooltip(texto);
            t.setShowDelay(Duration.millis(100));
            Tooltip.install(nodo, t);
        });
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
