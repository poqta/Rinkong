package ni.edu.uam.rinkong.database;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

public class JPAUtil {

    private static EntityManagerFactory entityManagerFactory;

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

    public static EntityManager getEntityManager() {
        iniciar();
        return entityManagerFactory.createEntityManager();
    }

    public static synchronized void cerrar() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
            entityManagerFactory = null;
        }
    }
}
