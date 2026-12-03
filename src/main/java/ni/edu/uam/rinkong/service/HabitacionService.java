package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.dao.HabitacionDAO;
import ni.edu.uam.rinkong.model.Habitacion;

import java.math.BigDecimal;
import ni.edu.uam.rinkong.seguridad.Auditoria;
import ni.edu.uam.rinkong.seguridad.Sesion;

import java.util.List;

public class HabitacionService {

    // Permite utilizar los métodos de HabitacionDAO
    private final HabitacionDAO dao = new HabitacionDAO();

    // Valida los datos antes de guardar una nueva habitación
    public Habitacion guardar(Habitacion habitacion) {
        Sesion.exigirAdministrador();
        validar(habitacion);
        dao.guardar(habitacion);
        Auditoria.registrar(Auditoria.CREACION, Auditoria.HABITACION, habitacion.getIdHabitacion(),
                "Hab. " + habitacion.getNumero() + " · " + habitacion.getTipo() + " · $" + habitacion.getPrecioNoche());
        return habitacion;
    }

    // Obtiene la lista de habitaciones registradas
    public List<Habitacion> listar() {
        return dao.listar();
    }

    // Busca una habitación después de validar su ID
    public Habitacion buscarPorId(Long id) {
        validarId(id);
        return dao.buscarPorId(id);
    }

    // Valida los datos y el ID antes de actualizar una habitación
    public Habitacion actualizar(Habitacion habitacion) {
        Sesion.exigirAdministrador();
        validar(habitacion);
        validarId(habitacion.getIdHabitacion());
        Habitacion antes = dao.buscarPorId(habitacion.getIdHabitacion());
        // El formulario no edita la limpieza: se conserva la que tenía
        if (antes != null) {
            habitacion.setEstadoLimpieza(antes.getEstadoLimpieza());
        }
        dao.actualizar(habitacion);

        // Un cambio de precio se registra aparte, con el precio anterior y el nuevo
        if (antes != null && antes.getPrecioNoche().compareTo(habitacion.getPrecioNoche()) != 0) {
            Auditoria.registrar(Auditoria.CAMBIO_PRECIO, Auditoria.HABITACION, habitacion.getIdHabitacion(),
                    "Hab. " + habitacion.getNumero() + ": $" + antes.getPrecioNoche() + " → $" + habitacion.getPrecioNoche());
        }
        Auditoria.registrar(Auditoria.ACTUALIZACION, Auditoria.HABITACION, habitacion.getIdHabitacion(),
                "Hab. " + habitacion.getNumero() + " · " + habitacion.getTipo() + " · " + habitacion.getEstado());
        return habitacion;
    }

    // Valida el ID antes de eliminar una habitación
    public void eliminar(Long id) {
        Sesion.exigirAdministrador();
        validarId(id);
        Habitacion antes = dao.buscarPorId(id);
        dao.eliminar(id);
        Auditoria.registrar(Auditoria.ELIMINACION, Auditoria.HABITACION, id,
                antes == null ? "Habitación #" + id : "Hab. " + antes.getNumero() + " · " + antes.getTipo());
    }

    /** Cambia el estado de limpieza (lo puede hacer cualquier usuario del hotel). */
    public void cambiarLimpieza(Habitacion habitacion, String estado) {
        if (!List.of(Habitacion.LIMPIA, Habitacion.SUCIA, Habitacion.EN_LIMPIEZA).contains(estado)) {
            throw new IllegalArgumentException("Estado de limpieza no válido");
        }
        String anterior = habitacion.getEstadoLimpieza();
        dao.cambiarLimpieza(habitacion.getIdHabitacion(), estado);
        habitacion.setEstadoLimpieza(estado);
        Auditoria.registrar(Auditoria.LIMPIEZA, Auditoria.HABITACION, habitacion.getIdHabitacion(),
                "Hab. " + habitacion.getNumero() + ": " + anterior + " → " + estado);
    }

    // Comprueba que los campos obligatorios tengan valores válidos
    private void validar(Habitacion habitacion) {
        if (habitacion == null) {
            throw new IllegalArgumentException("La habitación no puede ser nula");
        }
        if (habitacion.getNumero() == null || habitacion.getNumero().isBlank()) {
            throw new IllegalArgumentException("El número de habitación es obligatorio");
        }
        if (habitacion.getTipo() == null || habitacion.getTipo().isBlank()) {
            throw new IllegalArgumentException("El tipo de habitación es obligatorio");
        }

        // El precio debe ser mayor que cero
        if (habitacion.getPrecioNoche() == null || habitacion.getPrecioNoche().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio por noche debe ser mayor que cero");
        }
        if (habitacion.getEstado() == null || habitacion.getEstado().isBlank()) {
            throw new IllegalArgumentException("El estado de la habitación es obligatorio");
        }
    }

    // Verifica que el identificador sea válido antes de consultar el DAO
    private void validarId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador de habitación no es válido");
        }
    }
}
