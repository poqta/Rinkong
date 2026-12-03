package ni.edu.uam.rinkong.seguridad;

import ni.edu.uam.rinkong.dao.BitacoraDAO;
import ni.edu.uam.rinkong.model.Bitacora;

import java.util.List;

/**
 * Registra en la bitácora quién hizo qué y cuándo.
 *
 * Si por algún motivo no se puede guardar el registro, la operación del usuario
 * NO se interrumpe (solo se informa en la consola).
 */
public final class Auditoria {

    // Acciones
    public static final String INICIO_SESION = "Inicio de sesión";
    public static final String INTENTO_FALLIDO = "Intento fallido";
    public static final String CIERRE_SESION = "Cierre de sesión";
    public static final String SESION_EXPIRADA = "Sesión expirada";
    public static final String CREACION = "Creación";
    public static final String ACTUALIZACION = "Actualización";
    public static final String ELIMINACION = "Eliminación";
    public static final String CANCELACION = "Cancelación";
    public static final String CHECK_IN = "Check-in";
    public static final String CHECK_OUT = "Check-out";
    public static final String CAMBIO_PRECIO = "Cambio de precio";
    public static final String CAMBIO_CONTRASENA = "Cambio de contraseña";
    public static final String DESACTIVACION = "Desactivación";
    public static final String CARGO = "Cargo";
    public static final String PAGO = "Pago";
    public static final String ANULACION = "Anulación";
    public static final String LIMPIEZA = "Limpieza";
    public static final String CONFIGURACION = "Configuración";

    public static final List<String> ACCIONES = List.of(INICIO_SESION, INTENTO_FALLIDO, CIERRE_SESION,
            SESION_EXPIRADA, CREACION, ACTUALIZACION, ELIMINACION, CANCELACION, CHECK_IN, CHECK_OUT,
            CAMBIO_PRECIO, CAMBIO_CONTRASENA, DESACTIVACION, CARGO, PAGO, ANULACION, LIMPIEZA, CONFIGURACION);

    // Entidades
    public static final String RESERVA = "Reserva";
    public static final String HUESPED = "Huésped";
    public static final String HABITACION = "Habitación";
    public static final String USUARIO = "Usuario";
    public static final String OFERTA = "Oferta";
    public static final String SESION = "Sesión";
    public static final String CUENTA = "Cuenta";
    public static final String HOTEL = "Hotel";

    public static final List<String> ENTIDADES = List.of(RESERVA, HUESPED, HABITACION, USUARIO, OFERTA, SESION, CUENTA, HOTEL);

    private static final BitacoraDAO DAO = new BitacoraDAO();

    private Auditoria() {
    }

    /** Registra una acción del usuario que tiene la sesión abierta. */
    public static void registrar(String accion, String entidad, Long idEntidad, String detalle) {
        String usuario = Sesion.getUsuario() == null ? "sistema" : Sesion.getUsuario().getUsuario();
        registrarComo(usuario, accion, entidad, idEntidad, detalle);
    }

    /** Registra una acción a nombre de un usuario concreto (ej. un intento fallido de inicio de sesión). */
    public static void registrarComo(String usuario, String accion, String entidad, Long idEntidad, String detalle) {
        try {
            String quien = usuario == null || usuario.isBlank() ? "desconocido" : usuario.strip();
            if (quien.length() > 30) quien = quien.substring(0, 30);
            String texto = detalle != null && detalle.length() > 500 ? detalle.substring(0, 500) : detalle;
            DAO.guardar(new Bitacora(quien, accion, entidad, idEntidad, texto));
        } catch (RuntimeException e) {
            System.err.println("No se pudo registrar en la bitácora: " + e.getMessage());
        }
    }
}
