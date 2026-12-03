package ni.edu.uam.rinkong.reporte;

import java.math.BigDecimal;

/**
 * Una línea del estado de cuenta (hospedaje o consumo). JasperReports la lee con sus getters.
 */
public class FilaCuenta {

    private final String fecha;
    private final String concepto;
    private final Integer cantidad;
    private final BigDecimal precio;
    private final BigDecimal importe;

    public FilaCuenta(String fecha, String concepto, int cantidad, BigDecimal precio, BigDecimal importe) {
        this.fecha = fecha;
        this.concepto = concepto;
        this.cantidad = cantidad;
        this.precio = precio;
        this.importe = importe;
    }

    public String getFecha() { return fecha; }
    public String getConcepto() { return concepto; }
    public Integer getCantidad() { return cantidad; }
    public BigDecimal getPrecio() { return precio; }
    public BigDecimal getImporte() { return importe; }
}
