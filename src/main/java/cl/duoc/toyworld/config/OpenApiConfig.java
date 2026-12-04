package cl.duoc.toyworld.config;

import cl.duoc.toyworld.exception.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Swagger / OpenAPI. UI en http://localhost:8080/swagger-ui.html
 * - Define el esquema JWT (botón "Authorize").
 * - Por defecto todos los endpoints piden token; los públicos lo anulan con @SecurityRequirements vacío.
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI toyworldOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ToyWorld API")
                        .version("1.0.0")
                        .description("""
                                API REST de ToyWorld, tienda online de juguetes: autenticación JWT con renovación \
                                de token, usuarios y roles, catálogo (categorías y productos), órdenes de compra y blog.

                                **Cómo probar endpoints protegidos**
                                1. Ejecuta `POST /api/auth/login` (el ejemplo ya trae el admin de prueba).
                                2. Copia el `accessToken` de la respuesta.
                                3. Presiona **Authorize** 🔒 y pega solo el token (sin la palabra `Bearer`).
                                4. Cuando expire (30 min), usa `POST /api/auth/refresh` con el `refreshToken`.

                                Usuarios de prueba (solo desarrollo): `admin@toyworld.cl / Admin1234` (ADMIN) \
                                y `alagos@example.com / Cliente123` (CLIENTE).
                                """))
                .tags(List.of(
                        new Tag().name("Auth").description("Login, registro, renovación de token y perfil propio"),
                        new Tag().name("Productos").description("Juguetes a la venta. Lectura pública, escritura ADMIN"),
                        new Tag().name("Categorías").description("Categorías de juguetes. Lectura pública, escritura ADMIN"),
                        new Tag().name("Órdenes").description("Compras: crear, mis compras y gestión ADMIN"),
                        new Tag().name("Usuarios").description("Mantenedor de usuarios y roles (solo ADMIN)"),
                        new Tag().name("Blogs").description("Artículos del blog. Lectura pública, escritura ADMIN")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Pega el accessToken obtenido en /api/auth/login (sin 'Bearer ')")));
    }

    /**
     * Completa la documentación automáticamente:
     * - Agrega la respuesta 401 a todo endpoint protegido.
     * - Asigna el esquema ErrorResponse a toda respuesta 4xx/5xx sin cuerpo documentado.
     */
    @Bean
    @SuppressWarnings({"rawtypes", "unchecked"})
    public OpenApiCustomizer errorResponsesCustomizer() {
        return openApi -> {
            ModelConverters.getInstance().read(ErrorResponse.class)
                    .forEach((name, schema) -> openApi.getComponents().addSchemas(name, schema));

            Content errorContent = new Content().addMediaType("application/json",
                    new MediaType().schema(new Schema().$ref("#/components/schemas/ErrorResponse")));

            if (openApi.getPaths() == null) return;
            openApi.getPaths().values().forEach(path -> path.readOperations().forEach(op -> {
                // security == null => hereda el requisito global (JWT); lista vacía => endpoint público
                if (op.getSecurity() == null && !op.getResponses().containsKey("401")) {
                    op.getResponses().addApiResponse("401",
                            new ApiResponse().description("No autenticado: falta el token, es inválido o expiró"));
                }
                op.getResponses().forEach((code, response) -> {
                    if ((code.startsWith("4") || code.startsWith("5")) && response.getContent() == null) {
                        response.setContent(errorContent);
                    }
                });
            }));
        };
    }
}
