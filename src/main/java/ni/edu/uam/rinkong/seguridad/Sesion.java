package ni.edu.uam.rinkong.seguridad;

import ni.edu.uam.rinkong.model.Usuario;

/**
 * Guarda el usuario que inició sesión, para que cualquier pantalla pueda
 * consultar quién es y qué rol tiene.
 */
public final class Sesion {

    private static Usuario actual;

    private Sesion() {
    }

    public static void iniciar(Usuario usuario) {
        actual = usuario;
    }

    public static void cerrar() {
        actual = null;
    }

    public static Usuario getUsuario() {
        return actual;
    }

    public static boolean activa() {
        return actual != null;
    }

    /** true si el usuario actual es Administrador. */
    public static boolean esAdministrador() {
        return actual != null && actual.esAdministrador();
    }

    /** Lanza un error si el usuario actual no es Administrador. */
    public static void exigirAdministrador() {
        if (!esAdministrador()) {
            throw new IllegalStateException("Esta acción solo la puede hacer un Administrador");
        }
    }
}
