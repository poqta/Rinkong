package ni.edu.uam.rinkong.service;

import ni.edu.uam.rinkong.model.Habitacion;
import ni.edu.uam.rinkong.model.Huesped;
import ni.edu.uam.rinkong.model.Reserva;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EstadisticaServiceTest {

    private final EstadisticaService est = new EstadisticaService();
    private Habitacion h101;
    private Habitacion h201;
    private Habitacion h301;
    private List<Reserva> reservas;

    private static Habitacion hab(long id, String numero, String tipo, String precio, String estado) {
        Habitacion h = new Habitacion();
        h.setIdHabitacion(id);
        h.setNumero(numero);
        h.setTipo(tipo);
        h.setPrecioNoche(new BigDecimal(precio));
        h.setEstado(estado);
        return h;
    }

    private static Reserva res(Habitacion h, String entrada, String salida, String estado) {
        Reserva r = new Reserva(h, new Huesped("Ana", "López", null, null, "DOC001"),
                LocalDate.parse(entrada), LocalDate.parse(salida));
        r.setEstado(estado);
        return r;
    }

    @BeforeEach
    void datos() {
        h101 = hab(1, "101", "Doble", "100.00", "Disponible");
        h201 = hab(2, "201", "Suite", "200.00", "Disponible");
        h301 = hab(3, "301", "Suite", "300.00", "Mantenimiento");
        reservas = List.of(
                res(h101, "2026-11-01", "2026-11-04", Reserva.FINALIZADA),   // 3 noches x 100 = 300
                res(h201, "2026-11-10", "2026-11-12", Reserva.EN_CURSO),     // 2 noches x 200 = 400
                res(h101, "2026-12-05", "2026-12-06", Reserva.CONFIRMADA),   // 1 noche  x 100 = 100
                res(h201, "2026-12-01", "2026-12-08", Reserva.CANCELADA));   // no suma
    }

    @Test
    void elTotalEsNochesPorPrecio() {
        assertEquals(new BigDecimal("300.00"), EstadisticaService.total(reservas.get(0)));
        assertEquals(3, EstadisticaService.noches(reservas.get(0)));
    }

    @Test
    void lasCanceladasNoGeneranIngresoPeroEnCursoSi() {
        assertTrue(EstadisticaService.generaIngreso(reservas.get(1)));
        assertFalse(EstadisticaService.generaIngreso(reservas.get(3)));
    }

    @Test
    void resumenDelPeriodo() {
        var r = est.resumen(reservas);
        assertEquals(new BigDecimal("800.00"), r.ingresos());
        assertEquals(6, r.noches());
        assertEquals(new BigDecimal("133.33"), r.tarifaPromedio());
        assertEquals(4, r.reservas());
        assertEquals(0.25, r.tasaCancelacion(), 1e-9);
    }

    @Test
    void ingresosPorMesIncluyeMesesSinIngresos() {
        Map<YearMonth, BigDecimal> meses = est.ingresosPorMes(reservas, YearMonth.of(2026, 10), YearMonth.of(2026, 12));
        assertEquals(List.of(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12)), List.copyOf(meses.keySet()));
        assertEquals(BigDecimal.ZERO, meses.get(YearMonth.of(2026, 10)));
        assertEquals(new BigDecimal("700.00"), meses.get(YearMonth.of(2026, 11)));
        assertEquals(new BigDecimal("100.00"), meses.get(YearMonth.of(2026, 12)));
    }

    @Test
    void ocupacionDiariaIgnoraMantenimientoYDiaDeSalida() {
        Map<LocalDate, Double> dias = est.ocupacionDiaria(reservas, List.of(h101, h201, h301),
                LocalDate.parse("2026-11-03"), LocalDate.parse("2026-11-04"));
        assertEquals(0.5, dias.get(LocalDate.parse("2026-11-03")), 1e-9); // 1 de 2 operativas
        assertEquals(0.0, dias.get(LocalDate.parse("2026-11-04")), 1e-9); // el día de salida queda libre
    }

    @Test
    void reservasPorEstadoEnOrdenFijo() {
        Map<String, Long> estados = est.reservasPorEstado(reservas);
        assertEquals(List.of("Confirmada", "En curso", "Finalizada", "Cancelada"), List.copyOf(estados.keySet()));
        assertEquals(1L, estados.get("Cancelada"));
    }

    @Test
    void ingresosPorTipoOrdenadosDeMayorAMenor() {
        // Doble: 300 + 100 = 400 · Suite: 400 (en curso); la cancelada no suma
        Map<String, BigDecimal> tipos = est.ingresosPorTipo(
                List.of(reservas.get(0), reservas.get(1), reservas.get(2), reservas.get(3),
                        res(h201, "2026-11-20", "2026-11-21", Reserva.FINALIZADA)));  // Suite +200 = 600
        assertEquals(List.of("Suite", "Doble"), List.copyOf(tipos.keySet()));
        assertEquals(new BigDecimal("600.00"), tipos.get("Suite"));
        assertEquals(new BigDecimal("400.00"), tipos.get("Doble"));
    }

    @Test
    void enPeriodoFiltraPorFechaDeEntrada() {
        assertEquals(2, est.enPeriodo(reservas, LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31")).size());
    }
}
