package cl.duoc.toyworld.api;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifica las restricciones por rol definidas en SecurityConfig. */
class SeguridadApiTest extends ApiTestBase {

    private static final Map<String, Object> PRODUCTO = Map.of(
            "codigo", "JW-100", "nombre", "Peluche de prueba", "categoriaId", 1,
            "precio", 9990, "stock", 5, "img", "/img/oso-peluche.webp");

    @Test
    void catalogoYBlogSonPublicos() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(12));
        mvc.perform(get("/api/categorias")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(7));
        mvc.perform(get("/api/blogs")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void crearProductoSinTokenEs401() throws Exception {
        mvc.perform(post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(toJson(PRODUCTO)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearProductoComoClienteEs403() throws Exception {
        mvc.perform(post("/api/productos").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(PRODUCTO)))
                .andExpect(status().isForbidden());
    }

    @Test
    void crearProductoComoAdminEs201() throws Exception {
        mvc.perform(post("/api/productos").header("Authorization", bearer(ADMIN, ADMIN_CLAVE))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(PRODUCTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("JW-100"))
                .andExpect(jsonPath("$.categoriaNombre").value("Peluches"));
    }

    @Test
    void validacionDevuelveErroresPorCampo() throws Exception {
        mvc.perform(post("/api/productos").header("Authorization", bearer(ADMIN, ADMIN_CLAVE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("codigo", "JW-101", "nombre", "X", "categoriaId", 1, "precio", -5, "stock", 1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.precio").exists())
                .andExpect(jsonPath("$.errors.nombre").exists());
    }

    @Test
    void mantenedorDeUsuariosSoloAdmin() throws Exception {
        mvc.perform(get("/api/usuarios").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios").header("Authorization", bearer(ADMIN, ADMIN_CLAVE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clave").doesNotExist());
    }

    @Test
    void stockCriticoSoloAdmin() throws Exception {
        mvc.perform(get("/api/productos/criticos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/productos/criticos").header("Authorization", bearer(ADMIN, ADMIN_CLAVE)))
                .andExpect(status().isOk());
    }

    @Test
    void adminNoPuedeQuitarseSuPropioRol() throws Exception {
        String token = bearer(ADMIN, ADMIN_CLAVE);
        Long id = json.readTree(mvc.perform(get("/api/auth/me").header("Authorization", token))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(put("/api/usuarios/" + id).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("run", "11111111-1", "nombre", "Fernando", "apellidos", "Campos",
                                "correo", ADMIN, "rol", "cliente"))))
                .andExpect(status().isBadRequest());
    }
}
