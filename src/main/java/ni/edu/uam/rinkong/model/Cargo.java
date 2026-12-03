package ni.edu.uam.rinkong.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Consumo extra cargado a la cuenta de una reserva (restaurante, minibar, lavandería...).
 * El precio se guarda en dólares (US$).
 */
@Entity
@Table(name = "cargo", schema = "hotel")
public class Cargo {

    /** Categorías de consumo que ofrece la cuenta. */
    public static final java.util.List<String> CATEGORIAS = java.util.List.of(
            "Restaurante", "Bar / Minibar", "Lavandería", "Transporte", "Spa / Servicios",
            "Late check-out", "Daños", "Otro");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cargo")
    private Long idCargo;

    @Column(name = "id_reserva", nullable = false)
    private Long idReserva;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Column(name = "categoria", nullable = false, length = 30)
    private String categoria;

    @Column(name = "concepto", nullable = false, length = 150)
    private String concepto;

    @Column(name = "cantidad", nullable = false)
    private int cantidad = 1;

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "usuario", nullable = false, length = 30)
    private String usuario;

    public Cargo() {
    }

    public Cargo(Long idReserva, String categoria, String concepto, int cantidad, BigDecimal precioUnitario) {
        this.idReserva = idReserva;
        this.categoria = categoria;
        this.concepto = concepto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    /** Cantidad × precio unitario, en US$. */
    public BigDecimal getImporte() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    public Long getIdCargo() { return idCargo; }
    public Long getIdReserva() { return idReserva; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getCategoria() { return categoria; }
    public String getConcepto() { return concepto; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
}
