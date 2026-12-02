package ni.edu.uam.rinkong.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import ni.edu.uam.rinkong.database.JPAUtil;
import ni.edu.uam.rinkong.model.Bitacora;

import java.time.LocalDate;
import java.util.List;

/**
 * DAO de la bitácora de auditoría. Los registros solo se agregan, nunca se modifican.
 */
public class BitacoraDAO {

    public void guardar(Bitacora registro) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(registro);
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

    /**
     * Registros más recientes primero. Todos los filtros son opcionales (null = no se aplica).
     *
     * @param limite cantidad máxima de registros a devolver
     */
    public List<Bitacora> filtrar(String usuario, String accion, String entidad,
                                  LocalDate desde, LocalDate hasta, int limite) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder("SELECT b FROM Bitacora b WHERE 1 = 1");
            if (usuario != null) jpql.append(" AND b.usuario = :usuario");
            if (accion != null) jpql.append(" AND b.accion = :accion");
            if (entidad != null) jpql.append(" AND b.entidad = :entidad");
            if (desde != null) jpql.append(" AND b.fecha >= :desde");
            if (hasta != null) jpql.append(" AND b.fecha < :hasta");
            jpql.append(" ORDER BY b.fecha DESC, b.idBitacora DESC");

            var query = em.createQuery(jpql.toString(), Bitacora.class);
            if (usuario != null) query.setParameter("usuario", usuario);
            if (accion != null) query.setParameter("accion", accion);
            if (entidad != null) query.setParameter("entidad", entidad);
            if (desde != null) query.setParameter("desde", desde.atStartOfDay());
            if (hasta != null) query.setParameter("hasta", hasta.plusDays(1).atStartOfDay());
            return query.setMaxResults(limite).getResultList();
        } finally {
            em.close();
        }
    }

    /** Usuarios que aparecen en la bitácora (para el filtro). */
    public List<String> usuarios() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT DISTINCT b.usuario FROM Bitacora b ORDER BY b.usuario", String.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }
}
