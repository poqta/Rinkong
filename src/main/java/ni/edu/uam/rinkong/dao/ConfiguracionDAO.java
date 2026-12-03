package ni.edu.uam.rinkong.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import ni.edu.uam.rinkong.database.JPAUtil;
import ni.edu.uam.rinkong.model.Configuracion;

/**
 * Lee y guarda la configuración del hotel (fila única).
 */
public class ConfiguracionDAO {

    public Configuracion obtener() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Configuracion c = em.find(Configuracion.class, 1);
            return c != null ? c : new Configuracion();
        } finally {
            em.close();
        }
    }

    public void guardar(Configuracion configuracion) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.merge(configuracion);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }
}
