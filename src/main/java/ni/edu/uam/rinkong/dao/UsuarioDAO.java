package ni.edu.uam.rinkong.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import ni.edu.uam.rinkong.database.JPAUtil;
import ni.edu.uam.rinkong.model.Usuario;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DAO de los usuarios del sistema.
 */
public class UsuarioDAO {

    /** Busca un usuario por su nombre de usuario (sin distinguir mayúsculas). */
    public Usuario buscarPorUsuario(String usuario) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Usuario> resultado = em.createQuery(
                            "SELECT u FROM Usuario u WHERE LOWER(u.usuario) = LOWER(:usuario)", Usuario.class)
                    .setParameter("usuario", usuario)
                    .getResultList();
            return resultado.isEmpty() ? null : resultado.get(0);
        } finally {
            em.close();
        }
    }

    public List<Usuario> listar() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT u FROM Usuario u ORDER BY u.nombre", Usuario.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public Usuario buscarPorId(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(Usuario.class, id);
        } finally {
            em.close();
        }
    }

    /** Cantidad de administradores activos (para no dejar el sistema sin ninguno). */
    public long contarAdministradoresActivos() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT COUNT(u) FROM Usuario u WHERE u.rol = :rol AND u.activo = true", Long.class)
                    .setParameter("rol", Usuario.ADMINISTRADOR)
                    .getSingleResult();
        } finally {
            em.close();
        }
    }

    public void guardar(Usuario usuario) {
        ejecutar(em -> em.persist(usuario));
    }

    public void actualizar(Usuario usuario) {
        ejecutar(em -> em.merge(usuario));
    }

    /** Registra la fecha y hora del último inicio de sesión. */
    public void registrarAcceso(Long idUsuario) {
        ejecutar(em -> {
            Usuario u = em.find(Usuario.class, idUsuario);
            if (u != null) {
                u.setUltimoAcceso(LocalDateTime.now());
            }
        });
    }

    // Ejecuta una operación dentro de una transacción
    private void ejecutar(java.util.function.Consumer<EntityManager> operacion) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            operacion.accept(em);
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
}
