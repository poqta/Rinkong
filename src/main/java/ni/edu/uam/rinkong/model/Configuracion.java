package ni.edu.uam.rinkong.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Datos del hotel que usa el sistema: nombre, contacto, tipo de cambio,
 * impuestos y horarios. Hay una sola fila (id 1), editable por el Administrador.
 */
@Entity
@Table(name = "configuracion", schema = "hotel")
public class Configuracion {

    @Id
    @Column(name = "id_configuracion")
    private Integer idConfiguracion = 1;

    @Column(name = "nombre_hotel", nullable = false, length = 100)
    private String nombreHotel = "Hotel Rinkong";

    @Column(name = "ruc", length = 30)
    private String ruc;

    @Column(name = "direccion", length = 200)
    private String direccion;

    @Column(name = "telefono", length = 30)
    private String telefono;

    @Column(name = "correo", length = 150)
    private String correo;

    /** Córdobas (C$) por cada dólar (US$). */
    @Column(name = "tipo_cambio", nullable = false, precision = 10, scale = 4)
    private BigDecimal tipoCambio = new BigDecimal("36.6243");

    @Column(name = "tipo_cambio_fecha")
    private LocalDateTime tipoCambioFecha;

    /** IVA en porcentaje (ej. 15.00). */
    @Column(name = "iva", nullable = false, precision = 5, scale = 2)
    private BigDecimal iva = new BigDecimal("15.00");

    /** Impuesto de turismo (INTUR) en porcentaje, se aplica al hospedaje (ej. 2.00). */
    @Column(name = "impuesto_turismo", nullable = false, precision = 5, scale = 2)
    private BigDecimal impuestoTurismo = new BigDecimal("2.00");

    @Column(name = "hora_check_in", nullable = false)
    private LocalTime horaCheckIn = LocalTime.of(14, 0);

    @Column(name = "hora_check_out", nullable = false)
    private LocalTime horaCheckOut = LocalTime.of(12, 0);

    @Column(name = "mostrar_cordobas", nullable = false)
    private boolean mostrarCordobas = true;

    public Integer getIdConfiguracion() { return idConfiguracion; }
    public String getNombreHotel() { return nombreHotel; }
    public void setNombreHotel(String v) { this.nombreHotel = v; }
    public String getRuc() { return ruc; }
    public void setRuc(String v) { this.ruc = v; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String v) { this.direccion = v; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String v) { this.telefono = v; }
    public String getCorreo() { return correo; }
    public void setCorreo(String v) { this.correo = v; }
    public BigDecimal getTipoCambio() { return tipoCambio; }
    public void setTipoCambio(BigDecimal v) { this.tipoCambio = v; }
    public LocalDateTime getTipoCambioFecha() { return tipoCambioFecha; }
    public void setTipoCambioFecha(LocalDateTime v) { this.tipoCambioFecha = v; }
    public BigDecimal getIva() { return iva; }
    public void setIva(BigDecimal v) { this.iva = v; }
    public BigDecimal getImpuestoTurismo() { return impuestoTurismo; }
    public void setImpuestoTurismo(BigDecimal v) { this.impuestoTurismo = v; }
    public LocalTime getHoraCheckIn() { return horaCheckIn; }
    public void setHoraCheckIn(LocalTime v) { this.horaCheckIn = v; }
    public LocalTime getHoraCheckOut() { return horaCheckOut; }
    public void setHoraCheckOut(LocalTime v) { this.horaCheckOut = v; }
    public boolean isMostrarCordobas() { return mostrarCordobas; }
    public void setMostrarCordobas(boolean v) { this.mostrarCordobas = v; }
}
