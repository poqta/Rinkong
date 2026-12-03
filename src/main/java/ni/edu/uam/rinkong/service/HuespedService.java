package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.dao.HuespedDAO;
import ni.edu.uam.rinkong.model.Huesped;

import ni.edu.uam.rinkong.seguridad.Auditoria;
import ni.edu.uam.rinkong.seguridad.Sesion;

import java.util.List;

public class HuespedService {

    // Permite utilizar los métodos de HuespedDAO
    private final HuespedDAO dao = new HuespedDAO();

    // Valida los datos antes de guardar un nuevo huésped
    public Huesped guardar(Huesped huesped) {
        validar(huesped);
        dao.guardar(huesped);
        Auditoria.registrar(Auditoria.CREACION, Auditoria.HUESPED, huesped.getIdHuesped(), describir(huesped));
        return huesped;
    }

    // Obtiene la lista de huéspedes registrados
    public List<Huesped> listar() {
        return dao.listar();
    }

    // Busca un huésped después de validar su ID
    public Huesped buscarPorId(Long id) {
        validarId(id);
        return dao.buscarPorId(id);
    }

    // Valida los datos y el ID antes de actualizar un huésped
    public Huesped actualizar(Huesped huesped) {
        validar(huesped);
        validarId(huesped.getIdHuesped());
        dao.actualizar(huesped);
        Auditoria.registrar(Auditoria.ACTUALIZACION, Auditoria.HUESPED, huesped.getIdHuesped(), describir(huesped));
        return huesped;
    }

    // Valida el ID antes de eliminar un huésped
    public void eliminar(Long id) {
        // Solo el Administrador puede eliminar huéspedes
        Sesion.exigirAdministrador();
        validarId(id);
        Huesped antes = dao.buscarPorId(id);
        dao.eliminar(id);
        Auditoria.registrar(Auditoria.ELIMINACION, Auditoria.HUESPED, id,
                antes == null ? "Huésped #" + id : describir(antes));
    }

    // Comprueba los datos obligatorios y el formato de teléfono, correo y documento
    private void validar(Huesped huesped) {
        if (huesped == null) {
            throw new IllegalArgumentException("El huésped no puede ser nulo");
        }
        // Los campos opcionales vacíos se guardan como null (el correo es único en la base)
        huesped.setNombre(limpiar(huesped.getNombre()));
        huesped.setApellido(limpiar(huesped.getApellido()));
        huesped.setTelefono(limpiar(huesped.getTelefono()));
        huesped.setCorreo(limpiar(huesped.getCorreo()));
        huesped.setDocumento(limpiar(huesped.getDocumento()));

        for (String error : new String[]{
                Validaciones.nombre(huesped.getNombre(), "nombre"),
                Validaciones.nombre(huesped.getApellido(), "apellido"),
                Validaciones.telefono(huesped.getTelefono()),
                Validaciones.correo(huesped.getCorreo()),
                Validaciones.documento(huesped.getDocumento())}) {
            if (error != null) {
                throw new IllegalArgumentException(error);
            }
        }
    }

    private static String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private static String describir(Huesped h) {
        return h.getNombre() + " " + h.getApellido() + " (" + h.getDocumento() + ")";
    }

    // Verifica que el identificador sea válido antes de consultar el DAO
    private void validarId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador de huésped no es válido");
        }
    }
}
