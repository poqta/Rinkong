package ni.edu.uam.rinkong.servicioweb;

import ni.edu.uam.rinkong.servicioweb.FiltroOfertas.TipoFecha;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class FiltroOfertasTest {

    @Test
    void filtroPorVigenciaUsaSoloFechas() {
        FiltroOfertas f = new FiltroOfertas("201", "suite fin", 15, TipoFecha.VIGENCIA,
                LocalDate.of(2026, 12, 1).atStartOfDay(), LocalDate.of(2026, 12, 31).atTime(LocalTime.MAX), true);
        String q = f.consulta("id");
        assertTrue(q.contains("activa=eq.true"));
        assertTrue(q.contains("habitacion_numero=eq.201"));
        assertTrue(q.contains("titulo=ilike.*suite+fin*"));
        assertTrue(q.contains("descuento=gte.15"));
        assertTrue(q.contains("vigente_hasta=gte.2026-12-01"));
        assertTrue(q.contains("vigente_desde=lte.2026-12-31"));
    }

    @Test
    void filtroPorCreacionIncluyeHoraYElMinutoCompleto() {
        FiltroOfertas f = new FiltroOfertas(null, null, null, TipoFecha.CREACION,
                LocalDateTime.of(2026, 11, 30, 8, 0), LocalDateTime.of(2026, 11, 30, 18, 30), false);
        String q = f.consulta("id");
        assertTrue(q.contains("creada_en=gte.2026-11-30T08%3A00"));
        assertTrue(q.contains("creada_en=lt.2026-11-30T18%3A31"));
        assertFalse(q.contains("activa=eq"));
    }

    @Test
    void sinFiltrosSoloOrdena() {
        String q = new FiltroOfertas(null, null, null, TipoFecha.VIGENCIA, null, null, false).consulta("id");
        assertEquals("?select=id&order=vigente_desde.asc", q);
    }

    @Test
    void rangoInvertidoODescuentoFueraDeRangoSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> new FiltroOfertas(null, null, null, TipoFecha.CREACION,
                LocalDateTime.of(2026, 11, 30, 18, 0), LocalDateTime.of(2026, 11, 30, 8, 0), true).validar());
        assertThrows(IllegalArgumentException.class, () -> new FiltroOfertas(null, null, 95, TipoFecha.VIGENCIA,
                null, null, true).validar());
    }

    @Test
    void ofertaAplicaSiCubreAlgunaNocheDeLaEstadia() {
        Oferta o = new Oferta("101", "Promo", 10, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 10));
        assertTrue(o.aplicaEntre(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 6)));
        assertFalse(o.aplicaEntre(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5)));
        assertFalse(o.aplicaEntre(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 12)));
    }
}
