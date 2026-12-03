package ni.edu.uam.rinkong.model;

import ni.edu.uam.rinkong.seguridad.Sesion;
import ni.edu.uam.rinkong.service.ReservaService;
import ni.edu.uam.rinkong.service.UsuarioService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class ReservaTest {

    @Test
    void horasPorDefectoDeCheckInYCheckOut() {
        Reserva r = new Reserva(null, null, LocalDate.of(2026, 12, 1), null, LocalDate.of(2026, 12, 3), null);
        assertEquals(LocalDate.of(2026, 12, 1).atTime(14, 0), r.getEntrada());
        assertEquals(LocalDate.of(2026, 12, 3).atTime(12, 0), r.getSalida());
    }

    @Test
    void soloConfirmadaYEnCursoSonActivas() {
        Reserva r = new Reserva(null, null, LocalDate.now(), LocalDate.now().plusDays(1));
        assertTrue(r.esActiva());
        r.setEstado(Reserva.EN_CURSO);
        assertTrue(r.esActiva());
        r.setEstado(Reserva.FINALIZADA);
        assertFalse(r.esActiva());
        r.setEstado(Reserva.CANCELADA);
        assertFalse(r.esActiva());
    }

    @Test
    void descripcionParaLaBitacora() {
        Habitacion h = new Habitacion();
        h.setNumero("101");
        Reserva r = new Reserva(h, new Huesped("Carlos", "Martínez", null, null, "DOC001"),
                LocalDate.of(2026, 12, 1), LocalTime.of(15, 0), LocalDate.of(2026, 12, 4), LocalTime.of(11, 0));
        assertEquals("Hab. 101 · Carlos Martínez · 01/12/2026 → 04/12/2026", ReservaService.describir(r));
    }

    @Test
    void sinSesionDeAdministradorNoSePuedenCrearUsuarios() {
        Sesion.cerrar();
        assertThrows(IllegalStateException.class,
                () -> new UsuarioService().guardar(new Usuario("nuevo", "Nuevo", Usuario.RECEPCIONISTA), "secreto1"));

        Usuario recepcion = new Usuario("rec", "Recepción", Usuario.RECEPCIONISTA);
        Sesion.iniciar(recepcion);
        assertFalse(Sesion.esAdministrador());
        assertThrows(IllegalStateException.class, Sesion::exigirAdministrador);
        Sesion.cerrar();
    }
}
