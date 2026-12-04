package cl.duoc.toyworld.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base de las pruebas de integración: levanta la API completa sobre H2 con los datos del DataSeeder.
 * @Transactional: cada prueba deshace sus cambios al terminar (el stock vuelve a su valor original).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ApiTestBase {

    static final String ADMIN = "admin@toyworld.cl";
    static final String ADMIN_CLAVE = "Admin1234";
    static final String CLIENTE = "alagos@example.com";
    static final String CLIENTE_CLAVE = "Cliente123";

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    JsonNode login(String correo, String clave) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(java.util.Map.of("correo", correo, "clave", clave))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    String bearer(String correo, String clave) throws Exception {
        return "Bearer " + login(correo, clave).get("accessToken").asText();
    }

    String toJson(Object o) throws Exception {
        return json.writeValueAsString(o);
    }
}
