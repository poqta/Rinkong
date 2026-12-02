package ni.edu.uam.rinkong.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import ni.edu.uam.rinkong.componentes.BuscadorTabla;
import ni.edu.uam.rinkong.componentes.ComboBuscable;
import ni.edu.uam.rinkong.componentes.ExportadorCsv;
import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.dao.BitacoraDAO;
import ni.edu.uam.rinkong.model.Bitacora;
import ni.edu.uam.rinkong.seguridad.Auditoria;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Pantalla de la bitácora de auditoría (solo Administrador). Es de solo lectura.
 */
public class BitacoraController {

    private static final String TODOS = "Todos";
    private static final String TODAS = "Todas";
    private static final int LIMITE = 1000;
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @FXML
    private ComboBox<String> cmbUsuario;
    @FXML
    private ComboBox<String> cmbAccion;
    @FXML
    private ComboBox<String> cmbEntidad;
    @FXML
    private DatePicker dpDesde;
    @FXML
    private DatePicker dpHasta;
    @FXML
    private Label lblConteo;
    @FXML
    private TextField txtBuscar;
    @FXML
    private TableView<Bitacora> tabla;
    @FXML
    private TableColumn<Bitacora, String> colFecha;
    @FXML
    private TableColumn<Bitacora, String> colUsuario;
    @FXML
    private TableColumn<Bitacora, String> colAccion;
    @FXML
    private TableColumn<Bitacora, String> colEntidad;
    @FXML
    private TableColumn<Bitacora, String> colDetalle;

    private final BitacoraDAO dao = new BitacoraDAO();
    private final ObservableList<Bitacora> registros = FXCollections.observableArrayList();

    private ComboBuscable<String> buscadorUsuario;
    private ComboBuscable<String> buscadorAccion;
    private ComboBuscable<String> buscadorEntidad;

    @FXML
    public void initialize() {
        colFecha.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFecha().format(FECHA_HORA)));
        colUsuario.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsuario()));
        colAccion.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAccion()));
        colEntidad.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEntidad()));
        colDetalle.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDetalle() == null ? "" : d.getValue().getDetalle()));
        Insignias.aplicar(colAccion);

        tabla.setItems(registros);
        BuscadorTabla.aplicar(tabla, registros, txtBuscar,
                b -> b.getUsuario() + " " + b.getAccion() + " " + b.getEntidad() + " " + b.getDetalle(), lblConteo);

        buscadorUsuario = ComboBuscable.aplicar(cmbUsuario, s -> s);
        buscadorAccion = ComboBuscable.aplicar(cmbAccion, s -> s);
        buscadorEntidad = ComboBuscable.aplicar(cmbEntidad, s -> s);

        List<String> acciones = new ArrayList<>(List.of(TODAS));
        acciones.addAll(Auditoria.ACCIONES);
        buscadorAccion.setDatos(acciones);
        List<String> entidades = new ArrayList<>(List.of(TODAS));
        entidades.addAll(Auditoria.ENTIDADES);
        buscadorEntidad.setDatos(entidades);

        try {
            List<String> usuarios = new ArrayList<>(List.of(TODOS));
            usuarios.addAll(dao.usuarios());
            buscadorUsuario.setDatos(usuarios);
        } catch (RuntimeException e) {
            mostrarError(e);
        }
        QuitarFiltros();
    }

    @FXML
    public void Buscar() {
        try {
            if (dpDesde.getValue() != null && dpHasta.getValue() != null
                    && dpHasta.getValue().isBefore(dpDesde.getValue())) {
                throw new IllegalArgumentException("La fecha \"hasta\" no puede ser anterior a \"desde\"");
            }
            registros.setAll(dao.filtrar(
                    filtro(cmbUsuario.getValue(), TODOS),
                    filtro(cmbAccion.getValue(), TODAS),
                    filtro(cmbEntidad.getValue(), TODAS),
                    dpDesde.getValue(), dpHasta.getValue(), LIMITE));
        } catch (RuntimeException e) {
            mostrarError(e);
        }
    }

    @FXML
    public void QuitarFiltros() {
        buscadorUsuario.seleccionar(TODOS);
        buscadorAccion.seleccionar(TODAS);
        buscadorEntidad.seleccionar(TODAS);
        dpDesde.setValue(null);
        dpHasta.setValue(null);
        txtBuscar.clear();
        Buscar();
    }

    @FXML
    public void Exportar() {
        ExportadorCsv.exportar(tabla, "Bitacora");
    }

    private static String filtro(String valor, String todos) {
        return valor == null || valor.equals(todos) ? null : valor;
    }

    private void mostrarError(RuntimeException e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(e.getMessage() != null ? e.getMessage() : "Ocurrió un error inesperado");
        alert.showAndWait();
    }
}
