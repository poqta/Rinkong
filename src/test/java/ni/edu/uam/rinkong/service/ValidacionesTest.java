package ni.edu.uam.rinkong.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ValidacionesTest {

    @ParameterizedTest
    @ValueSource(strings = {"carlos@example.com", "ana.lopez@uam.edu.ni", "x_y+z@dominio.co"})
    void correosValidos(String correo) {
        assertNull(Validaciones.correo(correo));
    }

    @ParameterizedTest
    @ValueSource(strings = {"carlos", "carlos@", "@correo.com", "carlos@correo", "a b@c.com", "carlos@correo.c"})
    void correosInvalidos(String correo) {
        assertNotNull(Validaciones.correo(correo));
    }

    @Test
    void elCorreoEsOpcional() {
        assertNull(Validaciones.correo(""));
        assertNull(Validaciones.correo(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"88881111", "8888-1111", "+505 8888 1111", "(505) 2270-1234"})
    void telefonosValidos(String telefono) {
        assertNull(Validaciones.telefono(telefono));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1234", "8888-111a", "1234567890123456"})
    void telefonosInvalidos(String telefono) {
        assertNotNull(Validaciones.telefono(telefono));
    }

    @ParameterizedTest
    @ValueSource(strings = {"001-010190-0001A", "0010101900001A", "DOC001", "A1234567"})
    void documentosValidos(String documento) {
        assertNull(Validaciones.documento(documento));
    }

    @Test
    void aLaCedulaSinLetraSeLeExplicaQueFalta() {
        assertTrue(Validaciones.documento("001-010190-0001").contains("letra"));
    }

    @Test
    void elDocumentoEsObligatorio() {
        assertNotNull(Validaciones.documento(""));
        assertNotNull(Validaciones.documento("ab"));
        assertNotNull(Validaciones.documento("doc 001"));
    }

    @Test
    void nombresConTildesYEspaciosSonValidos() {
        assertNull(Validaciones.nombre("José Luis", "nombre"));
        assertNull(Validaciones.nombre("Úbeda Salinas", "apellido"));
        assertNull(Validaciones.nombre("O'Neill", "apellido"));
        assertNotNull(Validaciones.nombre("Carlos2", "nombre"));
        assertNotNull(Validaciones.nombre(" ", "nombre"));
    }
}
