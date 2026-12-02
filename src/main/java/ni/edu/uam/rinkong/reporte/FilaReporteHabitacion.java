package ni.edu.uam.rinkong.reporte;

import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Reserva;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Una fila del reporte de habitaciones: una habitación con su reserva activa (si tiene).
 * Una habitación sin reservas sale una vez con huésped y fechas vacías.
 * Una habitación con varias reservas activas sale una vez por cada reserva.
 */
public class FilaReporteHabitacion {

    private final String habitacion;
    private final String tipo;
    private final BigDecimal precioNoche;
    private final String estado;
    private final String huesped;
    private final Date fechaEntrada;
    private final Date fechaSalida;

    public FilaReporteHabitacion(Habitacion habitacion, Reserva reserva, String estado) {
        this.habitacion = habitacion.getNumero();
        this.tipo = habitacion.getTipo();
        this.precioNoche = habitacion.getPrecioNoche();
        this.estado = estado;

        if (reserva == null) {
            this.huesped = "—";
            this.fechaEntrada = null;
            this.fechaSalida = null;
        } else {
            this.huesped = reserva.getHuesped().getNombre() + " " + reserva.getHuesped().getApellido();
            // Fecha y hora de check-in / check-out
            this.fechaEntrada = java.sql.Timestamp.valueOf(reserva.getEntrada());
            this.fechaSalida = java.sql.Timestamp.valueOf(reserva.getSalida());
        }
    }

    public String getHabitacion() {
        return habitacion;
    }

    public String getTipo() {
        return tipo;
    }

    public BigDecimal getPrecioNoche() {
        return precioNoche;
    }

    public String getEstado() {
        return estado;
    }

    public String getHuesped() {
        return huesped;
    }

    public Date getFechaEntrada() {
        return fechaEntrada;
    }

    public Date getFechaSalida() {
        return fechaSalida;
    }
}
