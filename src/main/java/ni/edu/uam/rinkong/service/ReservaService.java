package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.dao.ReservaDAO;
import ni.edu.uam.rinkong.model.Reserva;
import ni.edu.uam.rinkong.seguridad.Auditoria;

import java.time.LocalDate;
import java.util.List;

public class ReservaService {

    // Permite utilizar los métodos de ReservaDAO
    private final ReservaDAO dao = new ReservaDAO();

    // Guarda una reserva
    public Reserva guardar(Reserva reserva) {
        validar(reserva);
        dao.guardar(reserva);
        Auditoria.registrar(Auditoria.CREACION, Auditoria.RESERVA, reserva.getIdReserva(), describir(reserva));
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
        Auditoria.registrar(Auditoria.ACTUALIZACION, Auditoria.RESERVA, reserva.getIdReserva(), describir(reserva));
        return reserva;
    }

    // Cancela una reserva
    public void cancelar(Long id) {
        validarId(id);
        dao.cancelar(id);
        registrarSobre(Auditoria.CANCELACION, id);
    }

    // Finaliza una reserva (check-out)
    public void finalizar(Long id) {
        validarId(id);
        dao.finalizar(id);
        registrarSobre(Auditoria.CHECK_OUT, id);
    }

    // Check-in: el huésped llegó (Confirmada -> En curso)
    public void checkIn(Long id) {
        validarId(id);
        dao.checkIn(id);
        registrarSobre(Auditoria.CHECK_IN, id);
    }

    // Elimina una reserva
    public void eliminar(Long id) {
        validarId(id);
        dao.eliminar(id);
        Auditoria.registrar(Auditoria.ELIMINACION, Auditoria.RESERVA, id, "Reserva #" + id);
    }

    // Registra en la bitácora una acción sobre una reserva ya existente
    private void registrarSobre(String accion, Long id) {
        Reserva r = dao.buscarPorId(id);
        Auditoria.registrar(accion, Auditoria.RESERVA, id, r == null ? "Reserva #" + id : describir(r));
    }

    /** Texto corto de una reserva para la bitácora (ej. "Hab. 101 · Carlos Martínez · 01/12/2026 → 04/12/2026"). */
    public static String describir(Reserva r) {
        java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String hab = r.getHabitacion() == null ? "?" : r.getHabitacion().getNumero();
        String hue = r.getHuesped() == null ? "?" : r.getHuesped().getNombre() + " " + r.getHuesped().getApellido();
        return "Hab. " + hab + " · " + hue + " · " + r.getFechaEntrada().format(f) + " → " + r.getFechaSalida().format(f);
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
