package ni.edu.uam.rinkong.seguridad;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContrasenasTest {

    @Test
    void laContrasenaCorrectaSeVerifica() {
        String hash = Contrasenas.cifrar("secreto123");
        assertTrue(Contrasenas.verificar("secreto123", hash));
    }

    @Test
    void unaContrasenaIncorrectaSeRechaza() {
        String hash = Contrasenas.cifrar("secreto123");
        assertFalse(Contrasenas.verificar("Secreto123", hash));
        assertFalse(Contrasenas.verificar("", hash));
    }

    @Test
    void elHashNoContieneLaContrasenaYUsaSalAleatoria() {
        String a = Contrasenas.cifrar("secreto123");
        String b = Contrasenas.cifrar("secreto123");
        assertFalse(a.contains("secreto123"));
        assertTrue(a.startsWith("pbkdf2$"));
        assertNotEquals(a, b, "Dos cifrados de la misma contraseña deben ser distintos (sal)");
    }

    @Test
    void unHashMalFormadoNoEsValido() {
        assertFalse(Contrasenas.verificar("x", "texto-cualquiera"));
        assertFalse(Contrasenas.verificar("x", "pbkdf2$abc$def$ghi"));
        assertFalse(Contrasenas.verificar("x", null));
        assertFalse(Contrasenas.verificar(null, Contrasenas.cifrar("x123456")));
    }

    @Test
    void noSePuedeCifrarUnaContrasenaVacia() {
        assertThrows(IllegalArgumentException.class, () -> Contrasenas.cifrar(""));
        assertThrows(IllegalArgumentException.class, () -> Contrasenas.cifrar(null));
    }
}
