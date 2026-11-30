package ni.edu.uam.rinkong.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import ni.edu.uam.rinkong.database.JPAUtil;
import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Huesped;
import ni.edu.uam.rinkong.model.Reserva;

import java.time.LocalDate;
import java.util.List;

public class ReservaDAO {

    // Guarda una reserva verificando disponibilidad
    public void guardar(Reserva reserva) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            Long idHabitacion = reserva.getHabitacion().getIdHabitacion();

            // Bloquea la habitación hasta terminar la transacción para evitar reservas simultáneas
            Habitacion habitacion = em.find(
                    Habitacion.class,
                    idHabitacion,
                    LockModeType.PESSIMISTIC_WRITE
            );

            if (habitacion == null) {
                throw new IllegalArgumentException("La habitación no existe");
            }

            if (!"Disponible".equals(habitacion.getEstado())) {
                throw new IllegalArgumentException("La habitación no está disponible");
            }

            // Verifica que no exista otra reserva confirmada en las mismas fechas
            if (existeConflicto(em, idHabitacion,
                    reserva.getFechaEntrada(), reserva.getFechaSalida(), null)) {
                throw new IllegalArgumentException(
                        "La habitación ya está reservada en esas fechas");
            }

            if (em.find(Huesped.class,
                    reserva.getHuesped().getIdHuesped()) == null) {
                throw new IllegalArgumentException("El huésped no existe");
            }

            reserva.setHabitacion(habitacion);
            reserva.setEstado("Confirmada");

            em.persist(reserva);
            tx.commit();

        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;

        } finally {
            em.close();
        }
    }

    // Conserva el nombre que utilizamos anteriormente
    public void guardarSeguro(Reserva reserva) {
        guardar(reserva);
    }

    // Lista todas las reservas
    public List<Reserva> listar() {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            // JOIN FETCH obtiene también la habitación y el huésped de cada reserva
            return em.createQuery(
                    "SELECT r FROM Reserva r " +
                            "JOIN FETCH r.habitacion " +
                            "JOIN FETCH r.huesped " +
                            "ORDER BY r.fechaEntrada",
                    Reserva.class
            ).getResultList();

        } finally {
            em.close();
        }
    }

    // Lista las reservas aplicando los filtros del reporte.
    // Cada filtro es opcional: si viene null, no se aplica.
    public List<Reserva> filtrar(Long idHuesped, Long idHabitacion, String estado,
                                 LocalDate desde, LocalDate hasta) {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            // Construye la consulta JPQL según los filtros seleccionados
            StringBuilder jpql = new StringBuilder(
                    "SELECT r FROM Reserva r " +
                            "JOIN FETCH r.habitacion h " +
                            "JOIN FETCH r.huesped g " +
                            "WHERE 1 = 1");

            if (idHuesped != null) {
                jpql.append(" AND g.idHuesped = :idHuesped");
            }
            if (idHabitacion != null) {
                jpql.append(" AND h.idHabitacion = :idHabitacion");
            }
            if (estado != null && !estado.isBlank()) {
                jpql.append(" AND r.estado = :estado");
            }
            // Rango de fechas: reservas que se cruzan con el período elegido
            if (desde != null) {
                jpql.append(" AND r.fechaSalida >= :desde");
            }
            if (hasta != null) {
                jpql.append(" AND r.fechaEntrada <= :hasta");
            }
            jpql.append(" ORDER BY r.fechaEntrada, h.numero");

            // Asigna los valores a los parámetros para ejecutar la consulta
            var query = em.createQuery(jpql.toString(), Reserva.class);

            if (idHuesped != null) {
                query.setParameter("idHuesped", idHuesped);
            }
            if (idHabitacion != null) {
                query.setParameter("idHabitacion", idHabitacion);
            }
            if (estado != null && !estado.isBlank()) {
                query.setParameter("estado", estado);
            }
            if (desde != null) {
                query.setParameter("desde", desde);
            }
            if (hasta != null) {
                query.setParameter("hasta", hasta);
            }

            return query.getResultList();

        } finally {
            em.close();
        }
    }

    // Busca una reserva por su ID
    public Reserva buscarPorId(Long id) {
        EntityManager em = JPAUtil.getEntityManager();

        try {
            return em.createQuery(
                            "SELECT r FROM Reserva r " +
                                    "JOIN FETCH r.habitacion " +
                                    "JOIN FETCH r.huesped " +
                                    "WHERE r.idReserva = :id",
                            Reserva.class
                    )
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst()
                    .orElse(null);

        } finally {
            em.close();
        }
    }

    // Actualiza una reserva existente
    public void actualizar(Reserva reserva) {
        actualizarSeguro(reserva);
    }

    // Actualiza verificando que no existan conflictos
    public void actualizarSeguro(Reserva reserva) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            // Primero consulta la habitación original
            Reserva actual = em.find(Reserva.class, reserva.getIdReserva());

            if (actual == null) {
                throw new IllegalArgumentException("La reserva no existe");
            }

            Long idHabitacion = actual.getHabitacion().getIdHabitacion();

            // Bloquea la habitación
            Habitacion habitacion = em.find(
                    Habitacion.class,
                    idHabitacion,
                    LockModeType.PESSIMISTIC_WRITE
            );

            // Vuelve a leer la reserva bloqueada para trabajar con sus datos actuales
            em.refresh(actual, LockModeType.PESSIMISTIC_WRITE);

            if (!"Confirmada".equals(actual.getEstado())) {
                throw new IllegalArgumentException(
                        "Solo se pueden actualizar reservas confirmadas");
            }

            if (!idHabitacion.equals(
                    reserva.getHabitacion().getIdHabitacion())) {
                throw new IllegalArgumentException(
                        "No se permite cambiar la habitación de la reserva");
            }

            if (!"Disponible".equals(habitacion.getEstado())) {
                throw new IllegalArgumentException(
                        "La habitación no está disponible");
            }

            // Ignora la reserva que estamos editando al buscar fechas traslapadas
            if (existeConflicto(em, idHabitacion,
                    reserva.getFechaEntrada(),
                    reserva.getFechaSalida(),
                    actual.getIdReserva())) {
                throw new IllegalArgumentException(
                        "La habitación ya está reservada en esas fechas");
            }

            Huesped huesped = em.find(
                    Huesped.class,
                    reserva.getHuesped().getIdHuesped()
            );

            if (huesped == null) {
                throw new IllegalArgumentException("El huésped no existe");
            }

            actual.setHuesped(huesped);
            actual.setFechaEntrada(reserva.getFechaEntrada());
            actual.setFechaSalida(reserva.getFechaSalida());

            tx.commit();

        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;

        } finally {
            em.close();
        }
    }

    // Cancela una reserva
    public void cancelar(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            Reserva reserva = em.find(
                    Reserva.class, id, LockModeType.PESSIMISTIC_WRITE
            );

            if (reserva == null) {
                throw new IllegalArgumentException("La reserva no existe");
            }

            if (!"Confirmada".equals(reserva.getEstado())) {
                throw new IllegalArgumentException(
                        "Solo se pueden cancelar reservas confirmadas");
            }

            // La cancelación cambia el estado sin borrar el registro
            reserva.setEstado("Cancelada");
            tx.commit();

        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;

        } finally {
            em.close();
        }
    }

    // Finaliza una reserva (check-out del huésped)
    public void finalizar(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            // Bloquea la reserva mientras se cambia su estado
            Reserva reserva = em.find(
                    Reserva.class, id, LockModeType.PESSIMISTIC_WRITE
            );

            if (reserva == null) {
                throw new IllegalArgumentException("La reserva no existe");
            }

            if (!"Confirmada".equals(reserva.getEstado())) {
                throw new IllegalArgumentException(
                        "Solo se pueden finalizar reservas confirmadas");
            }

            // No se puede hacer check-out de alguien que todavía no ha llegado
            if (reserva.getFechaEntrada().isAfter(LocalDate.now())) {
                throw new IllegalArgumentException(
                        "No se puede finalizar: la fecha de entrada todavía no ha llegado");
            }

            reserva.setEstado("Finalizada");
            tx.commit();

        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;

        } finally {
            em.close();
        }
    }

    // Elimina una reserva por su ID
    public void eliminar(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            Reserva reserva = em.find(Reserva.class, id);

            if (reserva != null) {
                em.remove(reserva);
            }

            tx.commit();

        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;

        } finally {
            em.close();
        }
    }

    // Consulta si existen fechas traslapadas
    public boolean existeConflicto(Long idHabitacion,
                                   LocalDate fechaEntrada,
                                   LocalDate fechaSalida) {

        EntityManager em = JPAUtil.getEntityManager();

        try {
            return existeConflicto(
                    em, idHabitacion, fechaEntrada, fechaSalida, null);

        } finally {
            em.close();
        }
    }

    // Consulta dentro de la misma transacción
    private boolean existeConflicto(EntityManager em,
                                    Long idHabitacion,
                                    LocalDate fechaEntrada,
                                    LocalDate fechaSalida,
                                    Long idReserva) {

        // Dos períodos se cruzan si la entrada de uno es anterior a la salida del otro
        // y su salida es posterior a la entrada del otro
        String consulta =
                "SELECT COUNT(r) FROM Reserva r " +
                        "WHERE r.habitacion.idHabitacion = :idHabitacion " +
                        "AND r.estado = 'Confirmada' " +
                        "AND r.fechaEntrada < :fechaSalida " +
                        "AND r.fechaSalida > :fechaEntrada ";

        // Al actualizar, excluye el mismo registro de la búsqueda de conflictos
        if (idReserva != null) {
            consulta += "AND r.idReserva <> :idReserva";
        }

        var query = em.createQuery(consulta, Long.class);

        query.setParameter("idHabitacion", idHabitacion);
        query.setParameter("fechaEntrada", fechaEntrada);
        query.setParameter("fechaSalida", fechaSalida);

        if (idReserva != null) {
            query.setParameter("idReserva", idReserva);
        }

        return query.getSingleResult() > 0;
    }
}
