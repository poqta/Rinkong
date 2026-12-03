package ni.edu.uam.rinkong.reporte;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import ni.edu.uam.rinkong.model.Cargo;
import ni.edu.uam.rinkong.model.Configuracion;
import ni.edu.uam.rinkong.model.Pago;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.service.ConfiguracionService;
import ni.edu.uam.rinkong.service.CuentaService.Cuenta;
import ni.edu.uam.rinkong.service.Moneda;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Llena el PDF "Estado de cuenta" del huésped con JasperReports.
 */
public class ReporteCuentaService {

    private static final String PLANTILLA = "/ni/edu/uam/rinkong/reportes/estado-cuenta.jrxml";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static JasperReport compilada;

    public JasperPrint llenar(Cuenta c) {
        Configuracion hotel = ConfiguracionService.actual();
        Reserva r = c.reserva();

        // Líneas: primero el hospedaje y luego cada consumo
        List<FilaCuenta> filas = new ArrayList<>();
        if (c.hospedaje().signum() > 0) {
            filas.add(new FilaCuenta(r.getFechaEntrada().format(FECHA),
                    "Hospedaje · Hab. " + r.getHabitacion().getNumero() + " (" + r.getHabitacion().getTipo() + ")",
                    (int) c.noches(), r.getHabitacion().getPrecioNoche(), c.hospedaje()));
        }
        for (Cargo cargo : c.cargos()) {
            filas.add(new FilaCuenta(cargo.getFecha().format(FECHA),
                    cargo.getCategoria() + " · " + cargo.getConcepto(),
                    cargo.getCantidad(), cargo.getPrecioUnitario(), cargo.getImporte()));
        }

        StringBuilder pagos = new StringBuilder();
        for (Pago p : c.pagos()) {
            pagos.append(p.getFecha().format(FECHA_HORA)).append("  ·  ").append(p.getMetodo()).append("  ·  ")
                    .append(Pago.USD.equals(p.getMoneda()) ? Moneda.usd(p.getMonto())
                            : Moneda.nio(p.getMonto()) + " (" + Moneda.usd(p.getMontoUsd()) + ")");
            if (p.getReferencia() != null) pagos.append("  ·  Ref. ").append(p.getReferencia());
            pagos.append('\n');
        }
        if (pagos.length() == 0) pagos.append("Sin pagos registrados");

        StringBuilder datos = new StringBuilder();
        if (hotel.getRuc() != null) datos.append("RUC ").append(hotel.getRuc()).append("\n");
        if (hotel.getDireccion() != null) datos.append(hotel.getDireccion()).append("\n");
        List<String> contacto = new ArrayList<>();
        if (hotel.getTelefono() != null) contacto.add("Tel. " + hotel.getTelefono());
        if (hotel.getCorreo() != null) contacto.add(hotel.getCorreo());
        datos.append(String.join(" · ", contacto));

        Map<String, Object> p = new HashMap<>();
        p.put("HOTEL_NOMBRE", hotel.getNombreHotel());
        p.put("HOTEL_DATOS", datos.toString().strip());
        p.put("GENERADO", LocalDateTime.now().format(FECHA_HORA));
        p.put("NUMERO", String.format("Reserva No. %06d", r.getIdReserva()));
        p.put("CLIENTE", r.getHuesped().getNombre() + " " + r.getHuesped().getApellido());
        p.put("DOCUMENTO", r.getHuesped().getDocumento());
        p.put("HABITACION", "Hab. " + r.getHabitacion().getNumero() + " · " + r.getHabitacion().getTipo());
        p.put("ESTADIA", "Entrada " + r.getEntrada().format(FECHA_HORA) + "\nSalida " + r.getSalida().format(FECHA_HORA)
                + "  ·  " + c.noches() + (c.noches() == 1 ? " noche" : " noches"));
        p.put("ESTADO", r.getEstado());
        p.put("SUBTOTAL", Moneda.usd(c.subtotal()));
        p.put("IVA_TEXTO", "IVA " + c.ivaPorcentaje().stripTrailingZeros().toPlainString() + "%");
        p.put("IVA", Moneda.usd(c.iva()));
        p.put("INTUR_TEXTO", "INTUR " + c.inturPorcentaje().stripTrailingZeros().toPlainString() + "% (hospedaje)");
        p.put("INTUR", Moneda.usd(c.intur()));
        p.put("TOTAL", Moneda.usd(c.total()));
        p.put("TOTAL_NIO", Moneda.nio(c.totalNio()));
        p.put("PAGADO", Moneda.usd(c.pagado()));
        p.put("SALDO", Moneda.usd(c.saldo().max(java.math.BigDecimal.ZERO)));
        p.put("SALDO_NIO", Moneda.nio(c.saldoNio().max(java.math.BigDecimal.ZERO)));
        p.put("TIPO_CAMBIO", "Tipo de cambio: C$ " + c.tipoCambio().stripTrailingZeros().toPlainString() + " por US$ 1");
        p.put("PAGOS", pagos.toString().strip());

        try {
            return JasperFillManager.fillReport(plantilla(), p, new JRBeanCollectionDataSource(filas));
        } catch (JRException e) {
            throw new IllegalStateException("No se pudo generar el estado de cuenta: " + e.getMessage(), e);
        }
    }

    private static synchronized JasperReport plantilla() throws JRException {
        if (compilada == null) {
            try (InputStream jrxml = ReporteCuentaService.class.getResourceAsStream(PLANTILLA)) {
                if (jrxml == null) throw new IllegalStateException("No se encontró la plantilla " + PLANTILLA);
                compilada = JasperCompileManager.compileReport(jrxml);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer la plantilla del estado de cuenta", e);
            }
        }
        return compilada;
    }
}
