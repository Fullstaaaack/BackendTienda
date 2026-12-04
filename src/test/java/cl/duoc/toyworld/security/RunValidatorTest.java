package cl.duoc.toyworld.security;

import cl.duoc.toyworld.validation.RunValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RunValidatorTest {

    @Test
    void aceptaRunsValidos() {
        assertTrue(RunValidator.esValido("12345678-5"));
        assertTrue(RunValidator.esValido("11.111.111-1"));
        assertTrue(RunValidator.esValido("9876543-3"));
    }

    @Test
    void rechazaDigitoVerificadorIncorrectoYFormato() {
        assertFalse(RunValidator.esValido("12345678-9"));
        assertFalse(RunValidator.esValido("123"));
        assertFalse(RunValidator.esValido("abc-1"));
    }

    @Test
    void normalizaPuntosYMayusculas() {
        assertEquals("12345678-K", RunValidator.normalizar(" 12.345.678-k "));
    }
}
