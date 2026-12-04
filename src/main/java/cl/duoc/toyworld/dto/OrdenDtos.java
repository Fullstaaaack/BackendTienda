package cl.duoc.toyworld.dto;

import cl.duoc.toyworld.entity.Direccion;
import cl.duoc.toyworld.entity.Orden;
import cl.duoc.toyworld.entity.OrdenItem;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

/** DTOs de órdenes. La respuesta tiene la misma forma que las órdenes del db.json del frontend. */
public final class OrdenDtos {

    private OrdenDtos() {
    }

    public record ClienteDto(
            @Schema(example = "Alejandra") @NotBlank @Size(max = 50) String nombre,
            @Schema(example = "Lagos") @NotBlank @Size(max = 100) String apellidos,
            @Schema(example = "alagos@example.com") @NotBlank @Email @Size(max = 120) String correo) {
    }

    public record DireccionEnvioDto(
            @Schema(example = "Los Crisantemos 450") @NotBlank @Size(max = 120) String calle,
            @Schema(example = "Depto 603") @Size(max = 30) String depto,
            @Schema(example = "Región Metropolitana de Santiago") @NotBlank @Size(max = 60) String region,
            @Schema(example = "Cerrillos") @NotBlank @Size(max = 60) String comuna,
            @Schema(example = "Dejar en conserjería") @Size(max = 200) String indicaciones) {
    }

    public record ItemRequest(
            @Schema(example = "1") @NotNull Long productoId,
            @Schema(example = "2") @NotNull @Min(1) @Max(99) Integer cantidad) {
    }

    @Schema(description = "Compra. Los precios NO se envían: el servidor los toma de la base de datos.")
    public record OrdenRequest(
            @Valid @NotNull ClienteDto cliente,
            @Valid @NotNull DireccionEnvioDto direccion,
            @Schema(example = "estandar", allowableValues = {"estandar", "express", "retiro"})
            @NotBlank @Pattern(regexp = "estandar|express|retiro", message = "debe ser estandar, express o retiro")
            String tipoEnvio,
            @ArraySchema(minItems = 1, maxItems = 50) @NotEmpty(message = "el carrito está vacío")
            @Size(max = 50) List<@Valid @NotNull ItemRequest> items,
            @Schema(description = "Modo demostración: true simula que el banco rechaza el pago", example = "false")
            Boolean simularRechazo) {
    }

    @Schema(description = "Cambio de estado [ADMIN]")
    public record EstadoRequest(
            @Schema(example = "pagada", allowableValues = {"pendiente", "pagada", "rechazada"})
            @NotBlank @Pattern(regexp = "(?i)pendiente|pagada|rechazada", message = "debe ser pendiente, pagada o rechazada")
            String estado) {
    }

    // ---------- Respuesta (misma forma que el frontend) ----------

    public record ClienteResponse(String nombre, String apellidos, String correo) {
    }

    public record DireccionResponse(String calle, String depto, String region, String comuna, String indicaciones) {
    }

    public record EnvioResponse(@Schema(example = "estandar") String tipo, @Schema(example = "3990") int costo) {
    }

    public record ItemResponse(Long productoId, String nombre, String img, int precioUnitario, int cantidad, int subtotal) {
        public static ItemResponse from(OrdenItem i) {
            return new ItemResponse(i.getProducto().getId(), i.getNombreProducto(), i.getImg(),
                    i.getPrecioUnitario(), i.getCantidad(), i.getSubtotal());
        }
    }

    @Schema(description = "Orden de compra")
    public record OrdenResponse(
            @Schema(example = "5") Long id,
            @Schema(example = "TW-20260005") String numero,
            Instant fecha,
            @Schema(description = "null si compró como visitante", example = "2") Long usuarioId,
            ClienteResponse cliente,
            DireccionResponse direccion,
            EnvioResponse envio,
            List<ItemResponse> items,
            @Schema(example = "45970") int subtotal,
            @Schema(example = "3990") int costoEnvio,
            @Schema(example = "49960") int total,
            @Schema(example = "pagada", allowableValues = {"pendiente", "pagada", "rechazada"}) String estado) {

        public static OrdenResponse from(Orden o) {
            Direccion d = o.getDireccion() == null ? new Direccion() : o.getDireccion();
            return new OrdenResponse(
                    o.getId(), o.getNumero(), o.getFecha(),
                    o.getUsuario() == null ? null : o.getUsuario().getId(),
                    new ClienteResponse(o.getClienteNombre(), o.getClienteApellidos(), o.getClienteCorreo()),
                    new DireccionResponse(nn(d.getCalle()), nn(d.getDepto()), nn(d.getRegion()), nn(d.getComuna()),
                            nn(o.getIndicaciones())),
                    new EnvioResponse(o.getTipoEnvio(), o.getCostoEnvio()),
                    o.getItems().stream().map(ItemResponse::from).toList(),
                    o.getSubtotal(), o.getCostoEnvio(), o.getTotal(), o.getEstado().json());
        }

        private static String nn(String s) {
            return s == null ? "" : s;
        }
    }
}
