package ni.edu.uam.rinkong.controller;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import ni.edu.uam.rinkong.componentes.Notificacion;
import ni.edu.uam.rinkong.componentes.SelectorHora;
import ni.edu.uam.rinkong.model.Configuracion;
import ni.edu.uam.rinkong.service.ConfiguracionService;
import ni.edu.uam.rinkong.service.Moneda;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

/**
 * Configuración del hotel (solo Administrador): datos, tipo de cambio, impuestos y horarios.
 */
public class ConfiguracionController {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private TextField txtNombre;
    @FXML
    private TextField txtRuc;
    @FXML
    private TextField txtTelefono;
    @FXML
    private TextField txtCorreo;
    @FXML
    private TextField txtDireccion;
    @FXML
    private TextField txtTipoCambio;
    @FXML
    private Label lblTipoCambioInfo;
    @FXML
    private CheckBox chkCordobas;
    @FXML
    private TextField txtConvertirUsd;
    @FXML
    private TextField txtConvertirNio;
    @FXML
    private TextField txtIva;
    @FXML
    private TextField txtIntur;
    @FXML
    private Label lblEjemploImpuestos;
    @FXML
    private SelectorHora hrCheckIn;
    @FXML
    private SelectorHora hrCheckOut;
    @FXML
    private Button btnGuardar;
    @FXML
    private Button btnConsultar;

    private final ConfiguracionService servicio = new ConfiguracionService();
    private boolean convirtiendo;

    @FXML
    public void initialize() {
        cargar(ConfiguracionService.actual());

        // Convertidor en ambos sentidos con el tipo de cambio escrito
        txtConvertirUsd.textProperty().addListener((o, a, b) -> convertir(true));
        txtConvertirNio.textProperty().addListener((o, a, b) -> convertir(false));
        txtTipoCambio.textProperty().addListener((o, a, b) -> {
            convertir(true);
            actualizarEjemplo();
        });
        txtIva.textProperty().addListener((o, a, b) -> actualizarEjemplo());
        txtIntur.textProperty().addListener((o, a, b) -> actualizarEjemplo());
        txtConvertirUsd.setText("100");
        actualizarEjemplo();
    }

    private void cargar(Configuracion c) {
        txtNombre.setText(c.getNombreHotel());
        txtRuc.setText(nulo(c.getRuc()));
        txtTelefono.setText(nulo(c.getTelefono()));
        txtCorreo.setText(nulo(c.getCorreo()));
        txtDireccion.setText(nulo(c.getDireccion()));
        txtTipoCambio.setText(c.getTipoCambio().stripTrailingZeros().toPlainString());
        lblTipoCambioInfo.setText(c.getTipoCambioFecha() == null
                ? "Tipo de cambio inicial (sin actualizar)"
                : "Última actualización: " + c.getTipoCambioFecha().format(FECHA_HORA));
        chkCordobas.setSelected(c.isMostrarCordobas());
        txtIva.setText(c.getIva().stripTrailingZeros().toPlainString());
        txtIntur.setText(c.getImpuestoTurismo().stripTrailingZeros().toPlainString());
        hrCheckIn.setHora(c.getHoraCheckIn());
        hrCheckOut.setHora(c.getHoraCheckOut());
    }

    @FXML
    public void Guardar() {
        try {
            Configuracion c = new Configuracion();
            Configuracion actual = ConfiguracionService.actual();
            c.setNombreHotel(txtNombre.getText().strip());
            c.setRuc(vacioANulo(txtRuc.getText()));
            c.setTelefono(vacioANulo(txtTelefono.getText()));
            c.setCorreo(vacioANulo(txtCorreo.getText()));
            c.setDireccion(vacioANulo(txtDireccion.getText()));
            c.setTipoCambio(numero(txtTipoCambio.getText(), "El tipo de cambio").setScale(4, RoundingMode.HALF_UP));
            c.setTipoCambioFecha(actual.getTipoCambioFecha());
            c.setMostrarCordobas(chkCordobas.isSelected());
            c.setIva(numero(txtIva.getText(), "El IVA").setScale(2, RoundingMode.HALF_UP));
            c.setImpuestoTurismo(numero(txtIntur.getText(), "El impuesto de turismo").setScale(2, RoundingMode.HALF_UP));
            c.setHoraCheckIn(hrCheckIn.getHora());
            c.setHoraCheckOut(hrCheckOut.getHora());

            servicio.guardar(c);
            cargar(c);
            PrincipalController.actualizarMarca();
            Notificacion.exito(txtNombre, "Configuración guardada");
        } catch (RuntimeException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getMessage());
            a.setHeaderText(null);
            a.showAndWait();
        }
    }

    @FXML
    public void Restablecer() {
        cargar(ConfiguracionService.actual());
    }

    /** Trae el tipo de cambio del día desde internet (no guarda hasta pulsar "Guardar"). */
    @FXML
    public void ConsultarTipoCambio() {
        Task<BigDecimal> tarea = new Task<>() {
            @Override
            protected BigDecimal call() {
                return servicio.consultarTipoCambioEnLinea();
            }
        };
        tarea.setOnRunning(e -> {
            btnConsultar.setDisable(true);
            lblTipoCambioInfo.setText("Consultando el tipo de cambio...");
        });
        tarea.setOnSucceeded(e -> {
            btnConsultar.setDisable(false);
            txtTipoCambio.setText(tarea.getValue().stripTrailingZeros().toPlainString());
            lblTipoCambioInfo.setText("Tipo de cambio de hoy según open.er-api.com: C$ " + tarea.getValue()
                    + " por US$ 1. Pulse \"Guardar configuración\" para usarlo.");
        });
        tarea.setOnFailed(e -> {
            btnConsultar.setDisable(false);
            lblTipoCambioInfo.setText(tarea.getException().getMessage());
        });
        Thread hilo = new Thread(tarea, "tipo-cambio");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void convertir(boolean desdeDolares) {
        if (convirtiendo) return;
        convirtiendo = true;
        try {
            BigDecimal tc = numeroONulo(txtTipoCambio.getText());
            if (tc == null || tc.signum() <= 0) return;
            if (desdeDolares) {
                BigDecimal usd = numeroONulo(txtConvertirUsd.getText());
                txtConvertirNio.setText(usd == null ? "" : Moneda.formato(Moneda.aCordobas(usd, tc)));
            } else {
                BigDecimal nio = numeroONulo(txtConvertirNio.getText());
                txtConvertirUsd.setText(nio == null ? "" : Moneda.formato(Moneda.aDolares(nio, tc)));
            }
        } finally {
            convirtiendo = false;
        }
    }

    // Muestra cómo quedaría una noche de US$ 100 con los impuestos escritos
    private void actualizarEjemplo() {
        BigDecimal iva = numeroONulo(txtIva.getText());
        BigDecimal intur = numeroONulo(txtIntur.getText());
        BigDecimal tc = numeroONulo(txtTipoCambio.getText());
        if (iva == null || intur == null || tc == null) {
            lblEjemploImpuestos.setText("Escriba números válidos para ver un ejemplo");
            return;
        }
        BigDecimal base = new BigDecimal("100.00");
        BigDecimal mIva = base.multiply(iva).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal mIntur = base.multiply(intur).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal total = base.add(mIva).add(mIntur);
        lblEjemploImpuestos.setText("Ejemplo: noche de " + Moneda.usd(base) + " + IVA " + Moneda.usd(mIva)
                + " + INTUR " + Moneda.usd(mIntur) + " = " + Moneda.usd(total) + "  (" + Moneda.nio(Moneda.aCordobas(total, tc)) + ")");
    }

    private static BigDecimal numero(String texto, String campo) {
        BigDecimal n = numeroONulo(texto);
        if (n == null) throw new IllegalArgumentException(campo + " debe ser un número (use punto decimal)");
        return n;
    }

    private static BigDecimal numeroONulo(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            return new BigDecimal(texto.strip().replace(",", "").replace("%", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String nulo(String s) {
        return s == null ? "" : s;
    }

    private static String vacioANulo(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
