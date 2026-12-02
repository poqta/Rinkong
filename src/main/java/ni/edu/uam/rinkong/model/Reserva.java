package ni.edu.uam.rinkong.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "reserva", schema = "hotel")
public class Reserva {

    /** Hora habitual de check-in del hotel. */
    public static final LocalTime HORA_ENTRADA_PREDETERMINADA = LocalTime.of(14, 0);
    /** Hora habitual de check-out del hotel. */
    public static final LocalTime HORA_SALIDA_PREDETERMINADA = LocalTime.of(12, 0);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private Long idReserva;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_habitacion", nullable = false)
    private Habitacion habitacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_huesped", nullable = false)
    private Huesped huesped;

    @Column(name = "fecha_entrada", nullable = false)
    private LocalDate fechaEntrada;

    @Column(name = "fecha_salida", nullable = false)
    private LocalDate fechaSalida;

    // Hora de llegada (check-in) y de salida (check-out) del huésped
    @Column(name = "hora_entrada", nullable = false)
    private LocalTime horaEntrada = HORA_ENTRADA_PREDETERMINADA;

    @Column(name = "hora_salida", nullable = false)
    private LocalTime horaSalida = HORA_SALIDA_PREDETERMINADA;

    @Column(name = "fecha_reserva", insertable = false, updatable = false)
    private LocalDateTime fechaReserva;

    @Column(name = "estado", nullable = false, length = 30)
    private String estado = "Confirmada";

    public Reserva() {
    }

    public Reserva(Habitacion habitacion, Huesped huesped,
                   LocalDate fechaEntrada, LocalDate fechaSalida) {
        this.habitacion = habitacion;
        this.huesped = huesped;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.estado = "Confirmada";
    }

    public Reserva(Habitacion habitacion, Huesped huesped,
                   LocalDate fechaEntrada, LocalTime horaEntrada,
                   LocalDate fechaSalida, LocalTime horaSalida) {
        this(habitacion, huesped, fechaEntrada, fechaSalida);
        setHoraEntrada(horaEntrada);
        setHoraSalida(horaSalida);
    }

    public Long getIdReserva() {
        return idReserva;
    }

    public void setIdReserva(Long idReserva) {
        this.idReserva = idReserva;
    }

    public Habitacion getHabitacion() {
        return habitacion;
    }

    public void setHabitacion(Habitacion habitacion) {
        this.habitacion = habitacion;
    }

    public Huesped getHuesped() {
        return huesped;
    }

    public void setHuesped(Huesped huesped) {
        this.huesped = huesped;
    }

    public LocalDate getFechaEntrada() {
        return fechaEntrada;
    }

    public void setFechaEntrada(LocalDate fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }

    public LocalDate getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(LocalDate fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public LocalTime getHoraEntrada() {
        return horaEntrada;
    }

    public void setHoraEntrada(LocalTime horaEntrada) {
        this.horaEntrada = horaEntrada != null ? horaEntrada : HORA_ENTRADA_PREDETERMINADA;
    }

    public LocalTime getHoraSalida() {
        return horaSalida;
    }

    public void setHoraSalida(LocalTime horaSalida) {
        this.horaSalida = horaSalida != null ? horaSalida : HORA_SALIDA_PREDETERMINADA;
    }

    /** Fecha y hora de llegada (check-in). */
    public LocalDateTime getEntrada() {
        return fechaEntrada == null ? null : fechaEntrada.atTime(horaEntrada);
    }

    /** Fecha y hora de salida (check-out). */
    public LocalDateTime getSalida() {
        return fechaSalida == null ? null : fechaSalida.atTime(horaSalida);
    }

    public LocalDateTime getFechaReserva() {
        return fechaReserva;
    }

    public void setFechaReserva(LocalDateTime fechaReserva) {
        this.fechaReserva = fechaReserva;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
