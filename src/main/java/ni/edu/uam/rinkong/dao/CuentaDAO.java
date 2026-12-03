package ni.edu.uam.rinkong.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import ni.edu.uam.rinkong.database.JPAUtil;
import ni.edu.uam.rinkong.model.Cargo;
import ni.edu.uam.rinkong.model.Pago;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Cargos y pagos de la cuenta de cada reserva.
 */
public class CuentaDAO {

    public List<Cargo> cargos(Long idReserva) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT c FROM Cargo c WHERE c.idReserva = :id ORDER BY c.fecha, c.idCargo", Cargo.class)
                    .setParameter("id", idReserva).getResultList();
        } finally {
            em.close();
        }
    }

    public List<Pago> pagos(Long idReserva) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Pago p WHERE p.idReserva = :id ORDER BY p.fecha, p.idPago", Pago.class)
                    .setParameter("id", idReserva).getResultList();
        } finally {
            em.close();
        }
    }

    /** Total de consumos extra por reserva (US$), para calcular saldos de muchas reservas a la vez. */
    public Map<Long, BigDecimal> extrasPorReserva() {
        return sumaPorReserva("SELECT c.idReserva, SUM(c.precioUnitario * c.cantidad) FROM Cargo c GROUP BY c.idReserva");
    }

    /** Total pagado por reserva (US$). */
    public Map<Long, BigDecimal> pagadoPorReserva() {
        return sumaPorReserva("SELECT p.idReserva, SUM(p.montoUsd) FROM Pago p GROUP BY p.idReserva");
    }

    private Map<Long, BigDecimal> sumaPorReserva(String jpql) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Map<Long, BigDecimal> mapa = new HashMap<>();
            for (Object[] fila : em.createQuery(jpql, Object[].class).getResultList()) {
                mapa.put((Long) fila[0], (BigDecimal) fila[1]);
            }
            return mapa;
        } finally {
            em.close();
        }
    }

    public void guardar(Object entidad) {
        ejecutar(em -> em.persist(entidad));
    }

    public void eliminarCargo(Long idCargo) {
        ejecutar(em -> {
            Cargo c = em.find(Cargo.class, idCargo);
            if (c != null) em.remove(c);
        });
    }

    public void eliminarPago(Long idPago) {
        ejecutar(em -> {
            Pago p = em.find(Pago.class, idPago);
            if (p != null) em.remove(p);
        });
    }

    private void ejecutar(Consumer<EntityManager> operacion) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            operacion.accept(em);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }
}
