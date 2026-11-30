package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.dao.ReservaDAO;
import ni.edu.uam.rinkong.model.Reserva;

import java.time.LocalDate;
import java.util.List;

public class ReservaService {

    // Permite utilizar los métodos de ReservaDAO
    private final ReservaDAO dao = new ReservaDAO();

    // Guarda una reserva
    public Reserva guardar(Reserva reserva) {
        validar(reserva);
        dao.guardar(reserva);
        return reserva;
    }

    // Lista todas las reservas
    public List<Reserva> listar() {
        return dao.listar();
    }

    // Lista las reservas según los filtros del reporte (todos opcionales)
    public List<Reserva> filtrar(Long idHuesped, Long idHabitacion, String estado,
                                 LocalDate desde, LocalDate hasta) {

        // Verifica que el rango de fechas seleccionado sea válido
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new IllegalArgumentException(
                    "La fecha \"hasta\" no puede ser anterior a la fecha \"desde\"");
        }
        return dao.filtrar(idHuesped, idHabitacion, estado, desde, hasta);
    }

    // Busca una reserva por su ID
    public Reserva buscarPorId(Long id) {
        validarId(id);
        return dao.buscarPorId(id);
    }

    // Actualiza una reserva
    public Reserva actualizar(Reserva reserva) {
        validar(reserva);
        validarId(reserva.getIdReserva());

        // El DAO verifica que no existan conflictos con otras reservas
        dao.actualizarSeguro(reserva);
        return reserva;
    }

    // Cancela una reserva
    public void cancelar(Long id) {
        validarId(id);
        dao.cancelar(id);
    }

    // Finaliza una reserva (check-out)
    public void finalizar(Long id) {
        validarId(id);
        dao.finalizar(id);
    }

    // Elimina una reserva
    public void eliminar(Long id) {
        validarId(id);
        dao.eliminar(id);
    }

    // Valida los datos de la reserva
    private void validar(Reserva reserva) {

        if (reserva == null) {
            throw new IllegalArgumentException(
                    "La reserva no puede ser nula");
        }

        if (reserva.getHabitacion() == null ||
                reserva.getHabitacion().getIdHabitacion() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una habitación");
        }

        if (reserva.getHuesped() == null ||
                reserva.getHuesped().getIdHuesped() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un huésped");
        }

        if (reserva.getFechaEntrada() == null ||
                reserva.getFechaSalida() == null) {
            throw new IllegalArgumentException(
                    "Las fechas de entrada y salida son obligatorias");
        }

        // Evita reservas con fechas invertidas o con entrada y salida el mismo día
        if (!reserva.getFechaSalida().isAfter(
                reserva.getFechaEntrada())) {
            throw new IllegalArgumentException(
                    "La fecha de salida debe ser posterior a la entrada");
        }
    }

    // Valida el identificador de la reserva
    private void validarId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El identificador de reserva no es válido");
        }
    }
}
