package cl.duoc.toyworld.api;

import cl.duoc.toyworld.entity.Producto;
import cl.duoc.toyworld.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrdenApiTest extends ApiTestBase {

    @Autowired
    ProductoRepository productoRepository;

    private Producto producto(String codigo) {
        return productoRepository.findAll().stream().filter(p -> p.getCodigo().equals(codigo)).findFirst().orElseThrow();
    }

    private Map<String, Object> compra(Long productoId, int cantidad, boolean rechazar) {
        Map<String, Object> m = new HashMap<>();
        m.put("cliente", Map.of("nombre", "Alejandra", "apellidos", "Lagos", "correo", CLIENTE));
        m.put("direccion", Map.of("calle", "Los Crisantemos 450", "region", "Región Metropolitana de Santiago",
                "comuna", "Cerrillos"));
        m.put("tipoEnvio", "estandar");
        m.put("items", List.of(Map.of("productoId", productoId, "cantidad", cantidad)));
        m.put("simularRechazo", rechazar);
        return m;
    }

    @Test
    void compraAprobadaDescuentaStockYCalculaTotalEnServidor() throws Exception {
        Producto oso = producto("JW-001"); // 19.990, stock 12
        int stockAntes = oso.getStock();
        mvc.perform(post("/api/ordenes").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(compra(oso.getId(), 2, false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("pagada"))
                .andExpect(jsonPath("$.subtotal").value(39980))
                .andExpect(jsonPath("$.costoEnvio").value(3990))
                .andExpect(jsonPath("$.total").value(43970))
                .andExpect(jsonPath("$.numero").exists());
        assertEquals(stockAntes - 2, productoRepository.findById(oso.getId()).orElseThrow().getStock());
    }

    @Test
    void precioConDescuentoLoPoneElServidor() throws Exception {
        Producto ferrari = producto("JW-002"); // 24.990 con 15% => 21.242
        mvc.perform(post("/api/ordenes").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(compra(ferrari.getId(), 1, false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].precioUnitario").value(21242));
    }

    @Test
    void pagoRechazadoNoTocaElStock() throws Exception {
        Producto oso = producto("JW-001");
        int stockAntes = oso.getStock();
        mvc.perform(post("/api/ordenes").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(compra(oso.getId(), 1, true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("rechazada"));
        assertEquals(stockAntes, productoRepository.findById(oso.getId()).orElseThrow().getStock());
    }

    @Test
    void sinStockSuficienteEs409() throws Exception {
        Producto cubo = producto("JW-010"); // stock 3
        mvc.perform(post("/api/ordenes").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(compra(cubo.getId(), 50, false))))
                .andExpect(status().isConflict());
    }

    @Test
    void visitantePuedeComprarSinToken() throws Exception {
        mvc.perform(post("/api/ordenes").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(compra(producto("JW-004").getId(), 1, false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioId").doesNotExist());
    }

    @Test
    void misComprasSoloMuestraLasPropias() throws Exception {
        mvc.perform(get("/api/ordenes/mias").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].cliente.correo").value(CLIENTE));
    }

    @Test
    void clienteNoVeOrdenesAjenasNiElListadoCompleto() throws Exception {
        String token = bearer(CLIENTE, CLIENTE_CLAVE);
        mvc.perform(get("/api/ordenes").header("Authorization", token)).andExpect(status().isForbidden());

        String todas = mvc.perform(get("/api/ordenes").header("Authorization", bearer(ADMIN, ADMIN_CLAVE)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (var o : json.readTree(todas)) {
            if (!CLIENTE.equals(o.get("cliente").get("correo").asText())) {
                mvc.perform(get("/api/ordenes/" + o.get("id").asLong()).header("Authorization", token))
                        .andExpect(status().isNotFound());
                return;
            }
        }
    }

    @Test
    void adminFiltraOrdenesPorUsuarioYEstado() throws Exception {
        String admin = bearer(ADMIN, ADMIN_CLAVE);
        String yo = mvc.perform(get("/api/auth/me").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE)))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(yo).get("id").asLong();
        mvc.perform(get("/api/ordenes").param("usuarioId", String.valueOf(id)).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/ordenes").param("estado", "rechazada").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void adminAnulaOrdenYElStockVuelve() throws Exception {
        String admin = bearer(ADMIN, ADMIN_CLAVE);
        Producto oso = producto("JW-001");
        int stockAntes = oso.getStock();
        String body = mvc.perform(post("/api/ordenes").header("Authorization", bearer(CLIENTE, CLIENTE_CLAVE))
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(compra(oso.getId(), 3, false))))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).get("id").asLong();

        mvc.perform(patch("/api/ordenes/" + id + "/estado").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("estado", "rechazada"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("rechazada"));
        assertEquals(stockAntes, productoRepository.findById(oso.getId()).orElseThrow().getStock());
    }
}
