package cl.duoc.toyworld.api;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthApiTest extends ApiTestBase {

    @Test
    void loginCorrectoEntregaAmbosTokens() throws Exception {
        JsonNode r = login(ADMIN, ADMIN_CLAVE);
        org.junit.jupiter.api.Assertions.assertFalse(r.get("accessToken").asText().isBlank());
        org.junit.jupiter.api.Assertions.assertFalse(r.get("refreshToken").asText().isBlank());
        org.junit.jupiter.api.Assertions.assertEquals("admin", r.get("usuario").get("rol").asText());
    }

    @Test
    void loginIncorrectoResponde401SinDecirQueFallo() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("correo", ADMIN, "clave", "malaClave"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Correo o contraseña incorrectos"));
    }

    @Test
    void usuarioDesactivadoNoPuedeEntrar() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("correo", "alfus@example.com", "clave", CLIENTE_CLAVE))))
                .andExpect(status().isForbidden());
    }

    @Test
    void meSinTokenEs401YConTokenDevuelveElUsuario() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(CLIENTE))
                .andExpect(jsonPath("$.clave").doesNotExist());
    }

    @Test
    void tokenInvalidoSeInforma() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer esto.no.es-un-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Token inválido"));
    }

    @Test
    void refreshRotaElTokenYNoSePuedeReutilizar() throws Exception {
        String refresh = login(CLIENTE, CLIENTE_CLAVE).get("refreshToken").asText();

        String body = mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("refreshToken", refresh))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andReturn().getResponse().getContentAsString();
        String nuevo = json.readTree(body).get("refreshToken").asText();
        org.junit.jupiter.api.Assertions.assertNotEquals(refresh, nuevo);

        // Reutilizar el viejo = posible robo: 401 y se revocan todas las sesiones (también el nuevo)
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("refreshToken", refresh))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("refreshToken", nuevo))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevocaElRefreshToken() throws Exception {
        String refresh = login(CLIENTE, CLIENTE_CLAVE).get("refreshToken").asText();
        mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("refreshToken", refresh))))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("refreshToken", refresh))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registroCreaClienteYValidaRun() throws Exception {
        Map<String, Object> nuevo = Map.of("run", "17654321-3", "nombre", "Camila", "apellidos", "Rojas",
                "correo", "Camila@Example.com", "clave", "Clave123",
                "direccion", Map.of("calle", "Av. Siempre Viva 742", "region", "Región de Valparaíso", "comuna", "Quilpué"));
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(toJson(nuevo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.rol").value("cliente"))
                .andExpect(jsonPath("$.usuario.correo").value("camila@example.com"));

        // Mismo correo otra vez -> 409
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(toJson(nuevo)))
                .andExpect(status().isConflict());

        // RUN con dígito verificador incorrecto -> 400 con el error en el campo
        Map<String, Object> malo = new java.util.HashMap<>(nuevo);
        malo.put("run", "17654321-0");
        malo.put("correo", "otra@example.com");
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(toJson(malo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.run", notNullValue()));
    }
}
