package ni.edu.uam.rinkong.reporte;

import ni.edu.uam.rinkong.model.Reserva;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Una fila del reporte de reservas.
 * JasperReports lee cada campo del .jrxml con su getter (ej. $F{huesped} -> getHuesped()).
 */
public class FilaReporteReserva {

    private final Long idReserva;
    private final String habitacion;
    private final String tipoHabitacion;
    private final String huesped;
    private final String documento;
    private final Date fechaEntrada;
    private final Date fechaSalida;
    private final Integer noches;
    private final BigDecimal precioNoche;
    private final BigDecimal total;
    private final String estado;

    public FilaReporteReserva(Reserva reserva) {
        LocalDate entrada = reserva.getFechaEntrada();
        LocalDate salida = reserva.getFechaSalida();
        int cantidadNoches = (int) ChronoUnit.DAYS.between(entrada, salida);
        BigDecimal precio = reserva.getHabitacion().getPrecioNoche();

        this.idReserva = reserva.getIdReserva();
        this.habitacion = reserva.getHabitacion().getNumero();
        this.tipoHabitacion = reserva.getHabitacion().getTipo();
        this.huesped = reserva.getHuesped().getNombre() + " " + reserva.getHuesped().getApellido();
        this.documento = reserva.getHuesped().getDocumento();
        // java.sql.Timestamp (fecha + hora de check-in/out) para que Jasper le dé formato dd/MM/yyyy HH:mm
        this.fechaEntrada = java.sql.Timestamp.valueOf(reserva.getEntrada());
        this.fechaSalida = java.sql.Timestamp.valueOf(reserva.getSalida());
        this.noches = cantidadNoches;
        this.precioNoche = precio;
        this.total = precio.multiply(BigDecimal.valueOf(cantidadNoches));
        this.estado = reserva.getEstado();
    }

    public Long getIdReserva() {
        return idReserva;
    }

    public String getHabitacion() {
        return habitacion;
    }

    public String getTipoHabitacion() {
        return tipoHabitacion;
    }

    public String getHuesped() {
        return huesped;
    }

    public String getDocumento() {
        return documento;
    }

    public Date getFechaEntrada() {
        return fechaEntrada;
    }

    public Date getFechaSalida() {
        return fechaSalida;
    }

    public Integer getNoches() {
        return noches;
    }

    public BigDecimal getPrecioNoche() {
        return precioNoche;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getEstado() {
        return estado;
    }
}
