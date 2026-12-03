package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.dao.UsuarioDAO;
import ni.edu.uam.rinkong.model.Usuario;
import ni.edu.uam.rinkong.seguridad.Auditoria;
import ni.edu.uam.rinkong.seguridad.Contrasenas;
import ni.edu.uam.rinkong.seguridad.Sesion;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Reglas de negocio de los usuarios: inicio de sesión y administración de cuentas.
 */
public class UsuarioService {

    private static final Pattern FORMATO_USUARIO = Pattern.compile("^[a-zA-Z0-9._-]{3,30}$");
    private static final int LARGO_MINIMO_CONTRASENA = 6;

    private final UsuarioDAO dao = new UsuarioDAO();

    /**
     * Comprueba usuario y contraseña. Si son correctos devuelve el usuario y registra el acceso.
     * El mensaje de error es el mismo si falla el usuario o la contraseña, para no dar pistas.
     */
    public Usuario autenticar(String usuario, String contrasena) {
        if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isEmpty()) {
            throw new IllegalArgumentException("Escriba su usuario y contraseña");
        }
        Usuario encontrado = dao.buscarPorUsuario(usuario.strip());
        if (encontrado == null || !Contrasenas.verificar(contrasena, encontrado.getContrasenaHash())) {
            // Si el usuario no existe se guarda enmascarado: a veces se escribe la contraseña en ese campo
            Auditoria.registrarComo(encontrado == null ? enmascarar(usuario) : encontrado.getUsuario(),
                    Auditoria.INTENTO_FALLIDO, Auditoria.SESION, null,
                    encontrado == null ? "Usuario inexistente" : "Contraseña incorrecta");
            throw new IllegalArgumentException("Usuario o contraseña incorrectos");
        }
        if (!encontrado.isActivo()) {
            Auditoria.registrarComo(encontrado.getUsuario(), Auditoria.INTENTO_FALLIDO, Auditoria.SESION,
                    encontrado.getIdUsuario(), "Usuario desactivado");
            throw new IllegalArgumentException("Este usuario está desactivado. Contacte al administrador.");
        }
        dao.registrarAcceso(encontrado.getIdUsuario());
        Auditoria.registrarComo(encontrado.getUsuario(), Auditoria.INICIO_SESION, Auditoria.SESION,
                encontrado.getIdUsuario(), "Rol: " + encontrado.getRol());
        return encontrado;
    }

    public List<Usuario> listar() {
        return dao.listar();
    }

    /** Crea un usuario nuevo (solo Administrador). */
    public Usuario guardar(Usuario usuario, String contrasena) {
        Sesion.exigirAdministrador();
        validar(usuario);
        validarContrasena(contrasena);
        if (dao.buscarPorUsuario(usuario.getUsuario()) != null) {
            throw new IllegalArgumentException("Ya existe un usuario llamado \"" + usuario.getUsuario() + "\"");
        }
        usuario.setContrasenaHash(Contrasenas.cifrar(contrasena));
        dao.guardar(usuario);
        Auditoria.registrar(Auditoria.CREACION, Auditoria.USUARIO, usuario.getIdUsuario(),
                usuario.getUsuario() + " · " + usuario.getRol());
        return usuario;
    }

    /**
     * Actualiza nombre, rol, estado y (si se escribe) la contraseña. Solo Administrador.
     * No permite dejar el sistema sin administradores activos.
     */
    public Usuario actualizar(Usuario cambios, String nuevaContrasena) {
        Sesion.exigirAdministrador();
        validar(cambios);
        Usuario actual = dao.buscarPorId(cambios.getIdUsuario());
        if (actual == null) {
            throw new IllegalArgumentException("El usuario ya no existe");
        }

        Usuario conMismoNombre = dao.buscarPorUsuario(cambios.getUsuario());
        if (conMismoNombre != null && !conMismoNombre.getIdUsuario().equals(actual.getIdUsuario())) {
            throw new IllegalArgumentException("Ya existe un usuario llamado \"" + cambios.getUsuario() + "\"");
        }

        boolean dejaDeSerAdminActivo = actual.esAdministrador() && actual.isActivo()
                && (!cambios.esAdministrador() || !cambios.isActivo());
        if (dejaDeSerAdminActivo && dao.contarAdministradoresActivos() <= 1) {
            throw new IllegalArgumentException("Debe quedar al menos un Administrador activo");
        }
        if (actual.getIdUsuario().equals(Sesion.getUsuario().getIdUsuario())
                && (!cambios.isActivo() || !cambios.esAdministrador())) {
            throw new IllegalArgumentException("No puede quitarse su propio rol de Administrador ni desactivarse");
        }

        boolean seDesactiva = actual.isActivo() && !cambios.isActivo();
        String rolAnterior = actual.getRol();
        actual.setUsuario(cambios.getUsuario().strip());
        actual.setNombre(cambios.getNombre().strip());
        actual.setRol(cambios.getRol());
        actual.setActivo(cambios.isActivo());
        if (nuevaContrasena != null && !nuevaContrasena.isEmpty()) {
            validarContrasena(nuevaContrasena);
            actual.setContrasenaHash(Contrasenas.cifrar(nuevaContrasena));
        }
        dao.actualizar(actual);

        StringBuilder detalle = new StringBuilder(actual.getUsuario());
        if (!rolAnterior.equals(actual.getRol())) detalle.append(" · rol ").append(rolAnterior).append(" → ").append(actual.getRol());
        if (nuevaContrasena != null && !nuevaContrasena.isEmpty()) detalle.append(" · contraseña restablecida");
        Auditoria.registrar(seDesactiva ? Auditoria.DESACTIVACION : Auditoria.ACTUALIZACION,
                Auditoria.USUARIO, actual.getIdUsuario(), detalle.toString());
        return actual;
    }

    /**
     * El usuario con la sesión abierta cambia su propia contraseña.
     * Debe escribir la actual para confirmar que es él.
     */
    public void cambiarContrasenaPropia(String actual, String nueva, String confirmacion) {
        Usuario yo = Sesion.getUsuario();
        if (yo == null) {
            throw new IllegalStateException("No hay una sesión abierta");
        }
        Usuario guardado = dao.buscarPorId(yo.getIdUsuario());
        if (guardado == null || !Contrasenas.verificar(actual, guardado.getContrasenaHash())) {
            throw new IllegalArgumentException("La contraseña actual no es correcta");
        }
        validarContrasena(nueva);
        if (!nueva.equals(confirmacion)) {
            throw new IllegalArgumentException("La nueva contraseña y su confirmación no coinciden");
        }
        if (nueva.equals(actual)) {
            throw new IllegalArgumentException("La nueva contraseña debe ser distinta de la actual");
        }
        guardado.setContrasenaHash(Contrasenas.cifrar(nueva));
        dao.actualizar(guardado);
        yo.setContrasenaHash(guardado.getContrasenaHash());
        Auditoria.registrar(Auditoria.CAMBIO_CONTRASENA, Auditoria.USUARIO, guardado.getIdUsuario(),
                guardado.getUsuario() + " cambió su propia contraseña");
    }

    /** "admin123" -> "ad******": no deja en la bitácora una posible contraseña. */
    static String enmascarar(String texto) {
        String t = texto == null ? "" : texto.strip();
        if (t.length() <= 2) return "**";
        return t.substring(0, 2) + "*".repeat(Math.min(t.length() - 2, 8));
    }

        private void validar(Usuario u) {
        if (u == null) {
            throw new IllegalArgumentException("El usuario no puede ser nulo");
        }
        if (u.getUsuario() == null || !FORMATO_USUARIO.matcher(u.getUsuario().strip()).matches()) {
            throw new IllegalArgumentException(
                    "El usuario debe tener de 3 a 30 caracteres: letras, números, punto, guion o guion bajo");
        }
        if (u.getNombre() == null || u.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre completo es obligatorio");
        }
        if (!Usuario.ADMINISTRADOR.equals(u.getRol()) && !Usuario.RECEPCIONISTA.equals(u.getRol())) {
            throw new IllegalArgumentException("Seleccione un rol válido");
        }
    }

    private void validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.length() < LARGO_MINIMO_CONTRASENA) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos " + LARGO_MINIMO_CONTRASENA + " caracteres");
        }
    }
}
