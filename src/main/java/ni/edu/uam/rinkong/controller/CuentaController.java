package ni.edu.uam.rinkong.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import ni.edu.uam.rinkong.PrincipalApplication;
import ni.edu.uam.rinkong.componentes.Animaciones;
import ni.edu.uam.rinkong.componentes.Dialogos;
import ni.edu.uam.rinkong.componentes.Insignias;
import ni.edu.uam.rinkong.componentes.Notificacion;
import ni.edu.uam.rinkong.componentes.VisorReporte;
import ni.edu.uam.rinkong.model.Cargo;
import ni.edu.uam.rinkong.model.Pago;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.reporte.ReporteCuentaService;
import ni.edu.uam.rinkong.seguridad.Sesion;
import ni.edu.uam.rinkong.service.CuentaService;
import ni.edu.uam.rinkong.service.CuentaService.Cuenta;
import ni.edu.uam.rinkong.service.CuentaService.ResultadoPago;
import ni.edu.uam.rinkong.service.Moneda;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Cuenta (folio) del huésped: detalle de cargos, consumos, impuestos y cobro en US$ o C$.
 */
public class CuentaController {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Una fila de la tabla: el hospedaje (sin cargo) o un consumo. */
    public record Linea(String fecha, String categoria, String concepto, int cantidad,
                        BigDecimal precio, BigDecimal importe, Cargo cargo) {
    }

    @FXML
    private Label lblNumero;
    @FXML
    private Label lblHuesped;
    @FXML
    private Label lblEstadia;
    @FXML
    private Label lblEstado;
    @FXML
    private Label lblSaldoGrande;
    @FXML
    private Label lblSaldoGrandeNio;
    @FXML
    private TableView<Linea> tablaLineas;
    @FXML
    private TableColumn<Linea, String> colFecha;
    @FXML
    private TableColumn<Linea, String> colCategoria;
    @FXML
    private TableColumn<Linea, String> colConcepto;
    @FXML
    private TableColumn<Linea, String> colCantidad;
    @FXML
    private TableColumn<Linea, String> colPrecio;
    @FXML
    private TableColumn<Linea, String> colImporte;
    @FXML
    private Button btnAnularCargo;
    @FXML
    private ComboBox<String> cmbCategoria;
    @FXML
    private TextField txtConcepto;
    @FXML
    private TextField txtCantidad;
    @FXML
    private TextField txtPrecio;
    @FXML
    private Button btnAgregarCargo;
    @FXML
    private Label lblCargoNio;
    @FXML
    private Label lblHospedaje;
    @FXML
    private Label lblExtras;
    @FXML
    private Label lblSubtotal;
    @FXML
    private Label lblIvaTexto;
    @FXML
    private Label lblIva;
    @FXML
    private Label lblInturTexto;
    @FXML
    private Label lblIntur;
    @FXML
    private Label lblTotal;
    @FXML
    private Label lblTotalNio;
    @FXML
    private Label lblPagado;
    @FXML
    private Label lblTipoCambio;
    @FXML
    private ToggleGroup grupoMoneda;
    @FXML
    private ToggleButton tglUsd;
    @FXML
    private ToggleButton tglNio;
    @FXML
    private ComboBox<String> cmbMetodo;
    @FXML
    private TextField txtMonto;
    @FXML
    private TextField txtReferencia;
    @FXML
    private Label lblVuelto;
    @FXML
    private Button btnCobrar;
    @FXML
    private Hyperlink lnkAnularPago;
    @FXML
    private ListView<Pago> listaPagos;
    @FXML
    private Label lblMensaje;

    private final CuentaService servicio = new CuentaService();
    private Long idReserva;
    private Cuenta cuenta;
    private Runnable alCambiar;

    /** Abre la cuenta de una reserva en una ventana. alCambiar se ejecuta al cerrar (para refrescar). */
    public static void abrir(Window duenio, Long idReserva, Runnable alCambiar) {
        try {
            FXMLLoader loader = new FXMLLoader(PrincipalApplication.class.getResource("cuenta-view.fxml"));
            Parent raiz = loader.load();
            CuentaController c = loader.getController();
            c.alCambiar = alCambiar;
            c.cargar(idReserva);

            Stage ventana = new Stage();
            ventana.setTitle("Cuenta del huésped · Reserva #" + idReserva);
            if (duenio != null) {
                ventana.initOwner(duenio);
                ventana.initModality(Modality.WINDOW_MODAL);
            }
            // Tamaño cómodo sin pasarse de la pantalla
            javafx.geometry.Rectangle2D pantalla = javafx.stage.Screen.getPrimary().getVisualBounds();
            ventana.setScene(new Scene(raiz, Math.min(1180, pantalla.getWidth() * 0.95),
                    Math.min(840, pantalla.getHeight() * 0.92)));
            ventana.setMinWidth(980);
            ventana.setMinHeight(640);
            ventana.setOnHidden(e -> {
                if (c.alCambiar != null) c.alCambiar.run();
            });
            ventana.show();
            Animaciones.aparecer(raiz);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo abrir la cuenta: " + e.getMessage(), e);
        }
    }

    @FXML
    public void initialize() {
        colFecha.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().fecha()));
        colCategoria.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().categoria()));
        colConcepto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().concepto()));
        colCantidad.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().cantidad())));
        colPrecio.setCellValueFactory(d -> new SimpleStringProperty(Moneda.formato(d.getValue().precio())));
        colImporte.setCellValueFactory(d -> new SimpleStringProperty(Moneda.formato(d.getValue().importe())));

        cmbCategoria.setItems(FXCollections.observableArrayList(Cargo.CATEGORIAS));
        cmbMetodo.setItems(FXCollections.observableArrayList(Pago.METODOS));
        cmbMetodo.setValue("Efectivo");

        // Pagos: "dd/MM/yyyy HH:mm · Efectivo · C$ 1,000.00 (US$ 27.30)"
        listaPagos.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(Pago p, boolean vacio) {
                super.updateItem(p, vacio);
                if (vacio || p == null) {
                    setText(null);
                    return;
                }
                String monto = Pago.USD.equals(p.getMoneda()) ? Moneda.usd(p.getMonto())
                        : Moneda.nio(p.getMonto()) + " (" + Moneda.usd(p.getMontoUsd()) + ")";
                setText(p.getFecha().format(FECHA_HORA) + "  ·  " + p.getMetodo() + "  ·  " + monto
                        + (p.getReferencia() == null ? "" : "  ·  Ref. " + p.getReferencia()));
            }
        });
        listaPagos.setPlaceholder(new Label("Todavía no hay pagos"));

        // Solo el Administrador anula consumos y pagos
        boolean admin = Sesion.esAdministrador();
        btnAnularCargo.setVisible(admin);
        btnAnularCargo.setManaged(admin);
        lnkAnularPago.setVisible(admin);
        btnAnularCargo.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> tablaLineas.getSelectionModel().getSelectedItem() == null
                        || tablaLineas.getSelectionModel().getSelectedItem().cargo() == null,
                tablaLineas.getSelectionModel().selectedItemProperty()));
        lnkAnularPago.disableProperty().bind(listaPagos.getSelectionModel().selectedItemProperty().isNull());

        // Vista previa del vuelto y del precio en córdobas
        txtMonto.textProperty().addListener((o, a, b) -> actualizarVuelto());
        grupoMoneda.selectedToggleProperty().addListener((o, antes, ahora) -> {
            if (ahora == null) antes.setSelected(true);
            actualizarVuelto();
        });
        cmbMetodo.valueProperty().addListener((o, a, metodo) -> {
            txtReferencia.setDisable("Efectivo".equals(metodo));
            actualizarVuelto();
        });
        txtReferencia.setDisable(true);
        txtPrecio.textProperty().addListener((o, a, b) -> {
            BigDecimal p = numero(b);
            lblCargoNio.setText(p == null ? "" : "Equivale a " + Moneda.enCordobas(p) + " por unidad");
        });
        txtMonto.setOnAction(e -> Cobrar());
        txtPrecio.setOnAction(e -> AgregarCargo());
    }

    /** Carga (o recarga) la cuenta de la reserva. */
    public void cargar(Long idReserva) {
        this.idReserva = idReserva;
        cuenta = servicio.cuenta(idReserva);
        Reserva r = cuenta.reserva();

        lblNumero.setText(String.format("CUENTA DEL HUÉSPED · RESERVA No. %06d", r.getIdReserva()));
        lblHuesped.setText(r.getHuesped().getNombre() + " " + r.getHuesped().getApellido());
        lblEstadia.setText("Hab. " + r.getHabitacion().getNumero() + " · " + r.getHabitacion().getTipo() + "  ·  "
                + r.getEntrada().format(FECHA_HORA) + "  →  " + r.getSalida().format(FECHA_HORA)
                + "  ·  " + cuenta.noches() + (cuenta.noches() == 1 ? " noche" : " noches"));
        lblEstado.setText(r.getEstado());
        lblEstado.getStyleClass().setAll("label", "badge", Insignias.claseDe(r.getEstado()));

        List<Linea> lineas = new ArrayList<>();
        if (cuenta.hospedaje().signum() > 0) {
            lineas.add(new Linea(r.getFechaEntrada().format(FECHA), "Hospedaje",
                    "Hab. " + r.getHabitacion().getNumero() + " (" + r.getHabitacion().getTipo() + ")",
                    (int) cuenta.noches(), r.getHabitacion().getPrecioNoche(), cuenta.hospedaje(), null));
        }
        for (Cargo c : cuenta.cargos()) {
            lineas.add(new Linea(c.getFecha().format(FECHA), c.getCategoria(), c.getConcepto(),
                    c.getCantidad(), c.getPrecioUnitario(), c.getImporte(), c));
        }
        tablaLineas.setItems(FXCollections.observableArrayList(lineas));
        listaPagos.setItems(FXCollections.observableArrayList(cuenta.pagos()));

        lblHospedaje.setText(Moneda.usd(cuenta.hospedaje()));
        lblExtras.setText(Moneda.usd(cuenta.extras()));
        lblSubtotal.setText(Moneda.usd(cuenta.subtotal()));
        lblIvaTexto.setText("IVA " + cuenta.ivaPorcentaje().stripTrailingZeros().toPlainString() + "%");
        lblIva.setText(Moneda.usd(cuenta.iva()));
        lblInturTexto.setText("INTUR " + cuenta.inturPorcentaje().stripTrailingZeros().toPlainString() + "% (hospedaje)");
        lblIntur.setText(Moneda.usd(cuenta.intur()));
        lblTotal.setText(Moneda.usd(cuenta.total()));
        lblTotalNio.setText(Moneda.nio(cuenta.totalNio()));
        lblPagado.setText(Moneda.usd(cuenta.pagado()));
        lblTipoCambio.setText("Tipo de cambio: C$ " + cuenta.tipoCambio().stripTrailingZeros().toPlainString() + " por US$ 1");

        BigDecimal saldo = cuenta.saldo();
        if (saldo.signum() > 0) {
            lblSaldoGrande.setText(Moneda.usd(saldo));
            lblSaldoGrandeNio.setText(Moneda.nio(cuenta.saldoNio()));
            lblSaldoGrande.getStyleClass().remove("saldo-cero");
        } else {
            lblSaldoGrande.setText("Pagada");
            lblSaldoGrandeNio.setText(saldo.signum() < 0 ? "A favor del huésped: " + Moneda.usd(saldo.negate()) : "Sin saldo pendiente");
            if (!lblSaldoGrande.getStyleClass().contains("saldo-cero")) lblSaldoGrande.getStyleClass().add("saldo-cero");
        }

        boolean cancelada = Reserva.CANCELADA.equals(r.getEstado());
        btnCobrar.setDisable(cancelada || cuenta.pagada());
        btnAgregarCargo.setDisable(cancelada);
        txtMonto.clear();
        actualizarVuelto();
    }

    @FXML
    public void AgregarCargo() {
        try {
            BigDecimal precio = numero(txtPrecio.getText());
            if (precio == null) throw new IllegalArgumentException("Escriba el precio en US$ (ej. 12.50)");
            int cantidad;
            try {
                cantidad = Integer.parseInt(txtCantidad.getText().strip());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("La cantidad debe ser un número entero");
            }
            Cargo c = servicio.agregarCargo(idReserva, cmbCategoria.getValue(), txtConcepto.getText(), cantidad, precio);
            txtConcepto.clear();
            txtPrecio.clear();
            txtCantidad.setText("1");
            cargar(idReserva);
            Notificacion.exito(tablaLineas, "Consumo agregado: " + c.getConcepto() + " · " + Moneda.usd(c.getImporte()));
        } catch (RuntimeException e) {
            error(e);
        }
    }

    @FXML
    public void AnularCargo() {
        Linea l = tablaLineas.getSelectionModel().getSelectedItem();
        if (l == null || l.cargo() == null) return;
        if (!Dialogos.confirmar(tablaLineas, "¿Anular este consumo?",
                l.concepto() + " · " + Moneda.usd(l.importe()) + "\n\nQuedará registrado en la bitácora.", "Anular", true)) {
            return;
        }
        try {
            servicio.anularCargo(l.cargo());
            cargar(idReserva);
            Notificacion.exito(tablaLineas, "Consumo anulado");
        } catch (RuntimeException e) {
            error(e);
        }
    }

    @FXML
    public void UsarSaldo() {
        if (cuenta == null || cuenta.pagada()) return;
        txtMonto.setText((tglUsd.isSelected() ? cuenta.saldo() : cuenta.saldoNio()).toPlainString());
    }

    @FXML
    public void Cobrar() {
        try {
            BigDecimal monto = numero(txtMonto.getText());
            if (monto == null) throw new IllegalArgumentException("Escriba el monto recibido");
            String moneda = tglUsd.isSelected() ? Pago.USD : Pago.NIO;
            String simbolo = Pago.USD.equals(moneda) ? "US$ " : "C$ ";
            if (!Dialogos.confirmar(btnCobrar, "¿Registrar el pago de " + simbolo + Moneda.formato(monto) + "?",
                    cmbMetodo.getValue() + (txtReferencia.getText().isBlank() ? "" : " · Ref. " + txtReferencia.getText().strip()),
                    "Cobrar", false)) {
                return;
            }
            ResultadoPago r = servicio.cobrar(idReserva, moneda, monto, cmbMetodo.getValue(), txtReferencia.getText());
            txtReferencia.clear();
            cargar(idReserva);
            String mensaje = "Pago registrado";
            if (r.vuelto().signum() > 0) {
                mensaje += " · Vuelto: " + simbolo + Moneda.formato(r.vuelto());
                Alert vuelto = new Alert(Alert.AlertType.INFORMATION,
                        "Entregue al huésped " + simbolo + Moneda.formato(r.vuelto()) + " de vuelto.");
                vuelto.setTitle("Vuelto");
                vuelto.setHeaderText("Vuelto: " + simbolo + Moneda.formato(r.vuelto()));
                vuelto.initOwner(btnCobrar.getScene().getWindow());
                vuelto.showAndWait();
            }
            lblMensaje.setText(mensaje + (r.cuenta().pagada() ? " · La cuenta quedó pagada" : ""));
            Notificacion.exito(btnCobrar, mensaje);
        } catch (RuntimeException e) {
            error(e);
        }
    }

    @FXML
    public void AnularPago() {
        Pago p = listaPagos.getSelectionModel().getSelectedItem();
        if (p == null) return;
        if (!Dialogos.confirmar(listaPagos, "¿Anular este pago?",
                (Pago.USD.equals(p.getMoneda()) ? Moneda.usd(p.getMonto()) : Moneda.nio(p.getMonto()))
                        + " · " + p.getMetodo() + "\n\nEl saldo volverá a aumentar y quedará en la bitácora.",
                "Anular pago", true)) {
            return;
        }
        try {
            servicio.anularPago(p);
            cargar(idReserva);
            Notificacion.exito(listaPagos, "Pago anulado");
        } catch (RuntimeException e) {
            error(e);
        }
    }

    @FXML
    public void EstadoCuentaPdf() {
        try {
            VisorReporte.mostrar(tablaLineas.getScene().getWindow(), new ReporteCuentaService().llenar(cuenta),
                    "Estado de cuenta · Reserva #" + idReserva, String.format("Estado_cuenta_%06d", idReserva));
        } catch (RuntimeException e) {
            error(e);
        }
    }

    @FXML
    public void Cerrar() {
        ((Stage) tablaLineas.getScene().getWindow()).close();
    }

    // Muestra cuánto se aplicaría y el vuelto antes de cobrar
    private void actualizarVuelto() {
        if (cuenta == null) return;
        if (cuenta.pagada()) {
            lblVuelto.setText("La cuenta no tiene saldo pendiente");
            return;
        }
        boolean usd = tglUsd.isSelected();
        BigDecimal saldo = usd ? cuenta.saldo() : cuenta.saldoNio();
        String simbolo = usd ? "US$ " : "C$ ";
        BigDecimal monto = numero(txtMonto.getText());
        if (monto == null) {
            lblVuelto.setText("Saldo a cobrar: " + simbolo + Moneda.formato(saldo));
        } else if (monto.compareTo(saldo) >= 0) {
            BigDecimal vuelto = monto.subtract(saldo);
            boolean efectivo = "Efectivo".equals(cmbMetodo.getValue());
            lblVuelto.setText(vuelto.signum() == 0 ? "Paga el saldo completo"
                    : efectivo ? "Vuelto: " + simbolo + Moneda.formato(vuelto)
                    : "Con " + cmbMetodo.getValue().toLowerCase() + " no puede pasar del saldo (" + simbolo + Moneda.formato(saldo) + ")");
        } else {
            lblVuelto.setText("Pago parcial · quedará pendiente " + simbolo + Moneda.formato(saldo.subtract(monto)));
        }
    }

    private void error(RuntimeException e) {
        String mensaje = e.getMessage() == null ? "Ocurrió un error inesperado" : e.getMessage();
        lblMensaje.setText(mensaje);
        Alert a = new Alert(Alert.AlertType.ERROR, mensaje);
        a.setHeaderText(null);
        a.initOwner(tablaLineas.getScene().getWindow());
        a.showAndWait();
    }

    private static BigDecimal numero(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            BigDecimal n = new BigDecimal(texto.strip().replace(",", ""));
            return n.signum() > 0 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
