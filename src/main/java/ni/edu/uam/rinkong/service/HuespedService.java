package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.dao.HuespedDAO;
import ni.edu.uam.rinkong.model.Huesped;

import ni.edu.uam.rinkong.seguridad.Sesion;

import java.util.List;

public class HuespedService {

    // Permite utilizar los métodos de HuespedDAO
    private final HuespedDAO dao = new HuespedDAO();

    // Valida los datos antes de guardar un nuevo huésped
    public Huesped guardar(Huesped huesped) {
        validar(huesped);
        dao.guardar(huesped);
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
        return huesped;
    }

    // Valida el ID antes de eliminar un huésped
    public void eliminar(Long id) {
        // Solo el Administrador puede eliminar huéspedes
        Sesion.exigirAdministrador();
        validarId(id);
        dao.eliminar(id);
    }

    // Comprueba que los datos obligatorios del huésped estén completos
    private void validar(Huesped huesped) {
        if (huesped == null) {
            throw new IllegalArgumentException("El huésped no puede ser nulo");
        }
        if (huesped.getNombre() == null || huesped.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del huésped es obligatorio");
        }
        if (huesped.getApellido() == null || huesped.getApellido().isBlank()) {
            throw new IllegalArgumentException("El apellido del huésped es obligatorio");
        }
        if (huesped.getDocumento() == null || huesped.getDocumento().isBlank()) {
            throw new IllegalArgumentException("El documento del huésped es obligatorio");
        }
    }

    // Verifica que el identificador sea válido antes de consultar el DAO
    private void validarId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador de huésped no es válido");
        }
    }
}
