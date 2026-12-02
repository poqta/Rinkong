package ni.edu.uam.rinkong.componentes;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class UtilidadesTest {

    @Test
    void horasEscritasDeVariasFormas() {
        assertEquals(LocalTime.of(8, 0), Horas.interpretar("8"));
        assertEquals(LocalTime.of(8, 30), Horas.interpretar("8:30"));
        assertEquals(LocalTime.of(8, 30), Horas.interpretar("0830"));
        assertEquals(LocalTime.of(8, 30), Horas.interpretar("830"));
        assertEquals(LocalTime.of(14, 15), Horas.interpretar("2:15 pm"));
        assertEquals(LocalTime.of(0, 0), Horas.interpretar("12 am"));
        assertEquals(LocalTime.of(23, 59), Horas.interpretar("23.59"));
    }

    @Test
    void horasInvalidas() {
        assertNull(Horas.interpretar("25:00"));
        assertNull(Horas.interpretar("abc"));
        assertNull(Horas.interpretar("13 pm"));
        assertNull(Horas.interpretar(null));
    }

    @Test
    void normalizarQuitaTildesYMayusculas() {
        assertEquals("martinez", ComboBuscable.normalizar("  Martínez "));
        assertEquals("unico nino", ComboBuscable.normalizar("ÚNICO Niño"));
    }

    @Test
    void claseDeInsigniaSegunEstado() {
        assertEquals("badge-en-curso", Insignias.claseDe("En curso"));
        assertEquals("badge-inicio-de-sesion", Insignias.claseDe("Inicio de sesión"));
    }

    @Test
    void csvEscapaSeparadoresYComillas() {
        assertEquals("simple", ExportadorCsv.escapar("simple"));
        assertEquals("\"a;b\"", ExportadorCsv.escapar("a;b"));
        assertEquals("\"dijo \"\"hola\"\"\"", ExportadorCsv.escapar("dijo \"hola\""));
        assertEquals("\"linea1\nlinea2\"", ExportadorCsv.escapar("linea1\nlinea2"));
    }
}
