package ni.edu.uam.rinkong.componentes;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import ni.edu.uam.rinkong.model.Huesped;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.service.EstadisticaService;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Ventana con el historial de un huésped: todas sus reservas y cuánto ha gastado.
 */
public final class HistorialHuesped {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat DINERO = new DecimalFormat("$#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));

    private HistorialHuesped() {
    }

    /**
     * @param reservas todas las reservas del huésped (de cualquier estado)
     */
    public static void mostrar(Window duenio, Huesped huesped, List<Reserva> reservas) {
        List<Reserva> ordenadas = reservas.stream()
                .sorted(Comparator.comparing(Reserva::getFechaEntrada).reversed())
                .toList();

        // Gastado = estadías finalizadas o en curso; próximas = confirmadas que aún no empiezan
        List<Reserva> estadias = ordenadas.stream()
                .filter(r -> Reserva.FINALIZADA.equals(r.getEstado()) || Reserva.EN_CURSO.equals(r.getEstado()))
                .toList();
        BigDecimal gastado = estadias.stream().map(EstadisticaService::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        long noches = estadias.stream().mapToLong(EstadisticaService::noches).sum();
        long proximas = ordenadas.stream()
                .filter(r -> Reserva.CONFIRMADA.equals(r.getEstado()) && !r.getFechaSalida().isBefore(LocalDate.now()))
                .count();
        long canceladas = ordenadas.stream().filter(r -> Reserva.CANCELADA.equals(r.getEstado())).count();
        String ultimaVisita = estadias.isEmpty() ? "Sin estadías" : estadias.get(0).getFechaEntrada().format(FECHA);

        // Encabezado
        Label miga = new Label("HISTORIAL DEL HUÉSPED");
        miga.getStyleClass().add("miga");
        Label nombre = new Label(huesped.getNombre() + " " + huesped.getApellido());
        nombre.getStyleClass().add("titulo-pagina");
        Label datos = new Label("Documento " + huesped.getDocumento()
                + (huesped.getTelefono() == null || huesped.getTelefono().isBlank() ? "" : " · Tel. " + huesped.getTelefono())
                + (huesped.getCorreo() == null || huesped.getCorreo().isBlank() ? "" : " · " + huesped.getCorreo()));
        datos.getStyleClass().add("subtitulo");
        VBox encabezado = new VBox(3, miga, nombre, datos);

        // Indicadores
        HBox indicadores = new HBox(14,
                indicador("TOTAL GASTADO", DINERO.format(gastado),
                        ni.edu.uam.rinkong.service.Moneda.enCordobas(gastado) + " · hospedaje sin impuestos", "kpi-dorado"),
                indicador("ESTADÍAS", String.valueOf(estadias.size()), noches + (noches == 1 ? " noche" : " noches"), "kpi-azul"),
                indicador("PRÓXIMAS", String.valueOf(proximas), "Reservas confirmadas", "kpi-verde"),
                indicador("ÚLTIMA VISITA", ultimaVisita, canceladas + " cancelada(s)", "kpi-morado"));

        // Tabla de reservas
        TableView<Reserva> tabla = new TableView<>(FXCollections.observableArrayList(ordenadas));
        tabla.getStyleClass().add("tabla");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setPlaceholder(new Label("Este huésped todavía no tiene reservas"));
        tabla.getColumns().add(columna("#", 50, r -> String.valueOf(r.getIdReserva())));
        tabla.getColumns().add(columna("Habitación", 120, r -> r.getHabitacion().getNumero() + " · " + r.getHabitacion().getTipo()));
        tabla.getColumns().add(columna("Entrada", 95, r -> r.getFechaEntrada().format(FECHA)));
        tabla.getColumns().add(columna("Salida", 95, r -> r.getFechaSalida().format(FECHA)));
        tabla.getColumns().add(columna("Noches", 60, r -> String.valueOf(EstadisticaService.noches(r))));
        tabla.getColumns().add(columna("Total", 90, r -> DINERO.format(EstadisticaService.total(r))));
        TableColumn<Reserva, String> estado = columna("Estado", 100, Reserva::getEstado);
        Insignias.aplicar(estado);
        tabla.getColumns().add(estado);
        VBox.setVgrow(tabla, Priority.ALWAYS);

        Stage ventana = new Stage();
        Button exportar = new Button("Exportar CSV");
        exportar.getStyleClass().add("boton-secundario");
        exportar.setOnAction(e -> ExportadorCsv.exportar(tabla,
                "Historial_" + huesped.getNombre().replace(' ', '_')));
        Button cerrar = new Button("Cerrar");
        cerrar.getStyleClass().addAll("boton", "boton-primario");
        cerrar.setPrefWidth(120);
        cerrar.setOnAction(e -> ventana.close());
        cerrar.setDefaultButton(true);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox pie = new HBox(10, espacio, exportar, cerrar);
        pie.setAlignment(Pos.CENTER_RIGHT);

        VBox tarjeta = new VBox(12, new Label(ordenadas.size() + " reserva(s)") {{
            getStyleClass().add("seccion-titulo");
        }}, tabla);
        tarjeta.getStyleClass().add("tarjeta");
        VBox.setVgrow(tarjeta, Priority.ALWAYS);

        VBox raiz = new VBox(18, encabezado, indicadores, tarjeta, pie);
        raiz.setPadding(new Insets(24, 28, 20, 28));
        raiz.getStyleClass().add("modulo");

        ventana.setTitle("Historial · " + huesped.getNombre() + " " + huesped.getApellido());
        if (duenio != null) {
            ventana.initOwner(duenio);
            ventana.initModality(Modality.WINDOW_MODAL);
        }
        ventana.setScene(new Scene(raiz, 900, 620));
        ventana.setMinWidth(720);
        ventana.setMinHeight(480);
        ventana.show();
        Animaciones.aparecer(raiz);
    }

    private static HBox indicador(String etiqueta, String valor, String nota, String color) {
        Label e = new Label(etiqueta);
        e.getStyleClass().add("kpi-etiqueta");
        Label v = new Label(valor);
        v.getStyleClass().add("kpi-valor");
        v.setStyle("-fx-font-size: 22px;");
        Label n = new Label(nota);
        n.getStyleClass().add("kpi-nota");
        HBox caja = new HBox(new VBox(2, e, v, n));
        caja.getStyleClass().addAll("kpi", color);
        caja.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(caja, Priority.ALWAYS);
        return caja;
    }

    private static TableColumn<Reserva, String> columna(String titulo, double ancho,
                                                        java.util.function.Function<Reserva, String> valor) {
        TableColumn<Reserva, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(d -> new SimpleStringProperty(valor.apply(d.getValue())));
        return c;
    }
}
