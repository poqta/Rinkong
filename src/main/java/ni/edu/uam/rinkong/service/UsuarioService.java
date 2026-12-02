package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.dao.UsuarioDAO;
import ni.edu.uam.rinkong.model.Usuario;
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
            throw new IllegalArgumentException("Usuario o contraseña incorrectos");
        }
        if (!encontrado.isActivo()) {
            throw new IllegalArgumentException("Este usuario está desactivado. Contacte al administrador.");
        }
        dao.registrarAcceso(encontrado.getIdUsuario());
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

        actual.setUsuario(cambios.getUsuario().strip());
        actual.setNombre(cambios.getNombre().strip());
        actual.setRol(cambios.getRol());
        actual.setActivo(cambios.isActivo());
        if (nuevaContrasena != null && !nuevaContrasena.isEmpty()) {
            validarContrasena(nuevaContrasena);
            actual.setContrasenaHash(Contrasenas.cifrar(nuevaContrasena));
        }
        dao.actualizar(actual);
        return actual;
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
