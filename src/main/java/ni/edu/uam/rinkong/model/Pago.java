package ni.edu.uam.rinkong.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Pago aplicado a la cuenta de una reserva. Se guarda en la moneda en que se pagó
 * (US$ o C$), con el tipo de cambio del momento y su equivalente en dólares.
 */
@Entity
@Table(name = "pago", schema = "hotel")
public class Pago {

    public static final String USD = "USD";
    public static final String NIO = "NIO";
    public static final java.util.List<String> METODOS = java.util.List.of("Efectivo", "Tarjeta", "Transferencia");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Long idPago;

    @Column(name = "id_reserva", nullable = false)
    private Long idReserva;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "moneda", nullable = false, length = 3)
    private String moneda;

    @Column(name = "monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(name = "tipo_cambio", nullable = false, precision = 10, scale = 4)
    private BigDecimal tipoCambio;

    @Column(name = "monto_usd", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoUsd;

    @Column(name = "metodo", nullable = false, length = 20)
    private String metodo;

    @Column(name = "referencia", length = 60)
    private String referencia;

    @Column(name = "usuario", nullable = false, length = 30)
    private String usuario;

    public Pago() {
    }

    public Pago(Long idReserva, String moneda, BigDecimal monto, BigDecimal tipoCambio,
                BigDecimal montoUsd, String metodo, String referencia) {
        this.idReserva = idReserva;
        this.moneda = moneda;
        this.monto = monto;
        this.tipoCambio = tipoCambio;
        this.montoUsd = montoUsd;
        this.metodo = metodo;
        this.referencia = referencia;
    }

    public Long getIdPago() { return idPago; }
    public Long getIdReserva() { return idReserva; }
    public LocalDateTime getFecha() { return fecha; }
    public String getMoneda() { return moneda; }
    public BigDecimal getMonto() { return monto; }
    public BigDecimal getTipoCambio() { return tipoCambio; }
    public BigDecimal getMontoUsd() { return montoUsd; }
    public String getMetodo() { return metodo; }
    public String getReferencia() { return referencia; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
}
