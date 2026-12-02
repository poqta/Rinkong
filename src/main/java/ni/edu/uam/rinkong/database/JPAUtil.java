package ni.edu.uam.rinkong.database;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

/**
 * Utilidad para crear y administrar el EntityManagerFactory de JPA.
 * Lee la contraseña de la base de datos desde la variable de entorno DB_PASSWORD.
 */
public class JPAUtil {

    private static EntityManagerFactory entityManagerFactory;

    /**
     * Inicializa la fábrica de EntityManager si aún no existe.
     * @throws RuntimeException si DB_PASSWORD no está configurada
     */
    public static synchronized void iniciar() {
        if (entityManagerFactory == null) {

            String password = System.getenv("DB_PASSWORD");

            Map<String, Object> propiedades = new HashMap<>();
            // Si existe la variable de entorno DB_PASSWORD se usa; si no, se usa la del persistence.xml
            if (password != null && !password.isEmpty()) {
                propiedades.put("jakarta.persistence.jdbc.password", password);
            }

            entityManagerFactory = Persistence.createEntityManagerFactory(
                    "RinkongPU", propiedades
            );
        }
    }

    /**
     * Crea un EntityManager listo para ejecutar operaciones de persistencia.
     * @return un nuevo EntityManager
     */
    public static EntityManager getEntityManager() {
        iniciar();
        return entityManagerFactory.createEntityManager();
    }

    /** Cierra la fábrica de entidades y libera sus recursos. */
    public static synchronized void cerrar() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
            entityManagerFactory = null;
        }
    }
}
