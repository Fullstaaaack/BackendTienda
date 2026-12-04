# ToyWorld API (backend)

API REST de **ToyWorld**, tienda online de juguetes. Reemplaza al `json-server` del frontend React.

- Spring Boot 3.5 · Java 21 · Spring Data JPA · MySQL 8.4
- Spring Security + **JWT** (access token) con **renovación** (refresh token con rotación)
- Roles **ADMIN** y **CLIENTE** · contraseñas con **BCrypt**
- Swagger / OpenAPI (springdoc) · Bean Validation · errores en JSON uniforme
- Pruebas: JUnit 5 + MockMvc sobre H2 en memoria

## Requisitos

- JDK 21
- Maven 3.9+ (o IntelliJ IDEA, que lo trae incluido)
- Docker Desktop (para MySQL) — o un MySQL 8 propio

## Cómo levantarlo

```bash
# 1. Base de datos MySQL en el puerto 3307
docker compose up -d

# 2. API en http://localhost:8080
mvn spring-boot:run
```

En IntelliJ: abrir la carpeta, esperar que Maven descargue las dependencias y ejecutar `ToyworldApplication`.

Al primer arranque se crean las tablas y se cargan los datos de ejemplo (los mismos del `db.json`):
7 categorías, 12 productos, 2 artículos de blog, 4 órdenes, roles ADMIN/CLIENTE y 4 usuarios.

> Si ya habían levantado la versión 0.5.0, borren la base para que el seed se cargue de nuevo:
> `docker compose down -v` y luego `docker compose up -d`.

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

### Usuarios de prueba (solo desarrollo)

| Correo | Contraseña | Rol |
|---|---|---|
| admin@toyworld.cl | Admin1234 | ADMIN |
| alagos@example.com | Cliente123 | CLIENTE |
| el.lagos@example.com | Cliente123 | CLIENTE |
| alfus@example.com | Cliente123 | CLIENTE (desactivado: no puede entrar) |

## Pruebas

```bash
mvn test
```

No necesitan MySQL: usan H2 en memoria (`src/test/resources/application.yml`).

| Archivo | Qué prueba |
|---|---|
| `JwtServiceTest` | Generar y verificar JWT, token adulterado, otra clave, token expirado |
| `RunValidatorTest` | RUN chileno con dígito verificador |
| `ReglasNegocioTest` | Slug de categorías y precio con descuento |
| `AuthApiTest` | Login, cuenta desactivada, `/me`, renovación con rotación, reutilización de refresh token, logout, registro |
| `SeguridadApiTest` | 401 sin token, 403 por rol, validaciones por campo, reglas del mantenedor de usuarios |
| `OrdenApiTest` | Compra con descuento de stock, precio calculado en el servidor, pago rechazado, sin stock, visitante, "mis compras", anulación |

## Variables de entorno

Ver `.env.example`. Todas tienen un valor por defecto para desarrollo local.

| Variable | Por defecto | Uso |
|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | localhost / 3307 / toyworld | Conexión MySQL |
| `DB_USER` / `DB_PASSWORD` | toyworld / toyworld123 | Credenciales MySQL |
| `JWT_SECRET` | (aleatoria) | Clave para firmar los JWT, mínimo 32 caracteres |
| `JWT_EXPIRATION_MINUTES` | 30 | Vida del access token |
| `JWT_REFRESH_DAYS` | 7 | Vida del refresh token |
| `CORS_ORIGINS` | http://localhost:5173 | Orígenes del frontend permitidos (separados por coma) |
| `SWAGGER_ENABLED` | true | Activa Swagger UI |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | admin@toyworld.cl / Admin1234 | Admin de prueba |

## Autenticación (JWT + renovación)

```
 Frontend                                   API
    │ POST /api/auth/login {correo, clave}    │
    │────────────────────────────────────────▶│ valida BCrypt
    │◀────────────────────────────────────────│ {accessToken (30 min), refreshToken (7 días), usuario}
    │                                         │
    │ GET /api/ordenes/mias                   │
    │ Authorization: Bearer <accessToken>     │
    │────────────────────────────────────────▶│ JwtAuthFilter verifica firma y expiración
    │◀────────────────────────────────────────│ 200
    │                                         │
    │ ... pasan 30 minutos ...                │
    │────────────────────────────────────────▶│
    │◀────────────────────────────────────────│ 401 {"message": "Token expirado"}
    │ POST /api/auth/refresh {refreshToken}   │
    │────────────────────────────────────────▶│ revoca el refresh usado (rotación)
    │◀────────────────────────────────────────│ {accessToken nuevo, refreshToken nuevo}
    │ reintenta la petición original          │
```

- **Access token**: JWT HS256 con `sub` (id), `correo`, `rol`, `iss`, `iat`, `exp`.
- **Refresh token**: valor aleatorio de 256 bits. En la BD solo se guarda su hash SHA-256.
  Cada uso lo revoca y entrega uno nuevo. Si alguien reutiliza uno ya usado (posible robo),
  se cierran **todas** las sesiones del usuario.
- El filtro relee al usuario desde la BD en cada petición: si un admin lo desactiva o le cambia el rol,
  el cambio aplica de inmediato aunque su token siga vigente.
- **Sesión al recargar**: el frontend guarda los tokens (localStorage) y al iniciar llama a `GET /api/auth/me`;
  si responde 401 intenta `POST /api/auth/refresh` y, si también falla, cierra la sesión.

## Endpoints y permisos

🌐 público · 👤 cualquier usuario logueado · 🔑 solo ADMIN

### Auth — `/api/auth`
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/login` | 🌐 | Iniciar sesión |
| POST | `/registro` | 🌐 | Crear cuenta de cliente (deja la sesión iniciada) |
| POST | `/refresh` | 🌐 | Renovar tokens |
| POST | `/logout` | 🌐 | Revocar el refresh token |
| GET | `/me` | 👤 | Usuario actual |
| PUT | `/me` | 👤 | Editar mi perfil / cambiar mi contraseña |

### Productos — `/api/productos`
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| GET | `/?categoriaId=&activo=&destacado=&enOferta=&q=` | 🌐 | Listar con filtros |
| GET | `/{id}` | 🌐 | Detalle |
| GET | `/criticos` | 🔑 | Stock ≤ stock crítico |
| POST / PUT / DELETE | `/`, `/{id}` | 🔑 | Mantenedor (409 si el código existe o si tiene ventas) |

### Categorías — `/api/categorias`
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| GET | `/`, `/{id}`, `/slug/{slug}` | 🌐 | Listar / detalle |
| POST / PUT / DELETE | `/`, `/{id}` | 🔑 | Mantenedor (409 si tiene productos) |

### Órdenes — `/api/ordenes`
| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/` | 🌐 / 👤 | Comprar. Con token queda en "Mis compras"; sin token es compra de visitante |
| GET | `/mias` | 👤 | Mis compras |
| GET | `/{id}` | 👤 | Detalle (el cliente solo ve las suyas) |
| GET | `/?estado=&usuarioId=` | 🔑 | Todas las órdenes (filtros opcionales) |
| PATCH | `/{id}/estado` | 🔑 | Cambiar estado (anular devuelve stock) |

La compra se procesa en **una transacción**: bloquea los productos (`SELECT ... FOR UPDATE`), valida stock,
calcula precios con descuento y total **en el servidor** (el navegador no envía precios), simula el pago
(`simularRechazo: true` = rechazado) y solo si se aprueba descuenta el stock.

### Usuarios — `/api/usuarios` y `/api/roles` (🔑)
CRUD completo. Reglas: un admin no puede quitarse su propio rol, ni desactivarse, ni eliminarse; siempre
queda al menos un admin activo; un usuario con compras se desactiva en vez de eliminarse; desactivar o
cambiar la clave cierra sus sesiones.

### Blogs — `/api/blogs`
GET 🌐 · POST / PUT / DELETE 🔑

### Formato de error

```json
{ "status": 400, "message": "Datos inválidos", "errors": { "run": "RUN inválido (ej: 12345678-5)" } }
```

| Código | Cuándo |
|---|---|
| 400 | Validación o petición mal formada |
| 401 | Sin token, token inválido/expirado o credenciales incorrectas |
| 403 | El rol no tiene permiso (o cuenta desactivada en el login) |
| 404 | No existe |
| 409 | Conflicto: duplicado, sin stock, tiene datos asociados |

## Seguridad aplicada

- Contraseñas con BCrypt; nunca se devuelven en las respuestas.
- Mismo mensaje para correo inexistente y contraseña incorrecta (no revela qué correos existen).
- El registro público siempre crea CLIENTES.
- CORS con lista blanca, sin `*`.
- Sin stack traces ni mensajes de la BD en las respuestas.
- Precios y totales calculados en el servidor; stock bloqueado durante la compra.
- Validación de RUN con dígito verificador, correos, largos y rangos en todos los DTO.
- URLs de imagen limitadas a `/img/...` o `https://` (bloquea `javascript:`).

## Estructura

```
src/main/java/cl/duoc/toyworld
├── config/        Swagger y datos iniciales
├── controller/    Endpoints REST
├── dto/           Objetos de entrada/salida (records)
├── entity/        Tablas JPA
├── exception/     Errores de negocio y manejador global
├── repository/    Acceso a datos (Spring Data JPA)
├── security/      JWT, filtro, reglas de acceso, CORS, BCrypt
├── service/       Reglas de negocio
└── validation/    Validador de RUN
```

## Modelo de datos

`roles` 1─N `usuarios` 1─N `ordenes` 1─N `orden_items` N─1 `productos` N─1 `categorias`
· `usuarios` 1─N `refresh_tokens` · `blogs` 1─N `blog_parrafos`
