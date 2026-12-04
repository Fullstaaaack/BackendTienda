package cl.duoc.toyworld.security;

import cl.duoc.toyworld.entity.Rol;
import cl.duoc.toyworld.entity.Usuario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRETO = "clave-de-pruebas-solo-para-tests-0123456789";

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(7L);
        u.setCorreo("test@toyworld.cl");
        u.setRol(new Rol(Rol.CLIENTE));
        return u;
    }

    @Test
    void generaYVerificaToken() {
        JwtService jwt = new JwtService(SECRETO, 30);
        String token = jwt.generar(usuario());
        assertEquals(7L, jwt.verificar(token));
        assertEquals(1800, jwt.getExpiracionSegundos());
    }

    @Test
    void rechazaTokenAdulterado() {
        JwtService jwt = new JwtService(SECRETO, 30);
        String token = jwt.generar(usuario());
        String adulterado = token.substring(0, token.length() - 3) + (token.endsWith("AAA") ? "BBB" : "AAA");
        var e = assertThrows(JwtService.TokenInvalidoException.class, () -> jwt.verificar(adulterado));
        assertFalse(e.isExpirado());
    }

    @Test
    void rechazaTokenFirmadoConOtraClave() {
        String token = new JwtService("otra-clave-distinta-de-al-menos-32-caracteres", 30).generar(usuario());
        assertThrows(JwtService.TokenInvalidoException.class, () -> new JwtService(SECRETO, 30).verificar(token));
    }

    @Test
    void detectaTokenExpirado() {
        JwtService jwt = new JwtService(SECRETO, -1); // expiró hace 1 minuto
        String token = jwt.generar(usuario());
        var e = assertThrows(JwtService.TokenInvalidoException.class, () -> jwt.verificar(token));
        assertTrue(e.isExpirado());
    }

    @Test
    void exigeClaveDeAlMenos32Caracteres() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corta", 30));
    }
}
