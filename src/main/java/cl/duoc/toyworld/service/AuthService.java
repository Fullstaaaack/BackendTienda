package cl.duoc.toyworld.service;

import cl.duoc.toyworld.dto.AuthDtos.*;
import cl.duoc.toyworld.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.toyworld.entity.Rol;
import cl.duoc.toyworld.entity.Usuario;
import cl.duoc.toyworld.exception.ApiException;
import cl.duoc.toyworld.repository.RolRepository;
import cl.duoc.toyworld.repository.UsuarioRepository;
import cl.duoc.toyworld.security.JwtService;
import cl.duoc.toyworld.validation.RunValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    /** Mismo mensaje si el correo no existe o la clave es incorrecta: no se revela qué correos están registrados. */
    private static final String CREDENCIALES_INVALIDAS = "Correo o contraseña incorrectos";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthResponse login(LoginRequest req) {
        Usuario u = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(req.correo()))
                .orElseThrow(() -> ApiException.unauthorized(CREDENCIALES_INVALIDAS));
        if (!passwordEncoder.matches(req.clave(), u.getClave())) {
            throw ApiException.unauthorized(CREDENCIALES_INVALIDAS);
        }
        if (!u.isActivo()) {
            throw ApiException.forbidden("Tu cuenta está desactivada. Contacta a ToyWorld");
        }
        return emitir(u);
    }

    public AuthResponse registrar(RegistroRequest req) {
        String correo = Usuario.normalizarCorreo(req.correo());
        String run = RunValidator.normalizar(req.run());
        if (usuarioRepository.existsByCorreo(correo)) {
            throw ApiException.conflict("Ya existe una cuenta con ese correo");
        }
        if (usuarioRepository.existsByRun(run)) {
            throw ApiException.conflict("Ya existe una cuenta con ese RUN");
        }
        Usuario u = new Usuario();
        u.setRun(run);
        u.setNombre(req.nombre().trim());
        u.setApellidos(req.apellidos().trim());
        u.setCorreo(correo);
        u.setClave(passwordEncoder.encode(req.clave()));
        // El registro público SIEMPRE crea clientes: un admin solo lo puede crear otro admin
        u.setRol(rolRepository.findByNombre(Rol.CLIENTE).orElseThrow());
        u.setTelefono(req.telefono() == null ? null : req.telefono().trim());
        if (req.direccion() != null) u.setDireccion(req.direccion().toEntity());
        return emitir(usuarioRepository.save(u));
    }

    /**
     * Renueva la sesión: entrega un access token nuevo y rota el refresh token.
     * noRollbackFor: si el token fue reutilizado se responde 401, pero la revocación debe quedar guardada.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse renovar(RefreshRequest req) {
        Usuario u = refreshTokenService.consumir(req.refreshToken());
        if (!u.isActivo()) {
            throw ApiException.unauthorized("Tu cuenta está desactivada");
        }
        return emitir(u);
    }

    public void logout(RefreshRequest req) {
        refreshTokenService.revocar(req.refreshToken());
    }

    @Transactional(readOnly = true)
    public UsuarioResponse yo(Long usuarioId) {
        return UsuarioResponse.from(obtener(usuarioId));
    }

    public UsuarioResponse actualizarPerfil(Long usuarioId, PerfilRequest req) {
        Usuario u = obtener(usuarioId);
        u.setNombre(req.nombre().trim());
        u.setApellidos(req.apellidos().trim());
        u.setTelefono(req.telefono() == null ? null : req.telefono().trim());
        if (req.direccion() != null) u.setDireccion(req.direccion().toEntity());

        if (req.claveNueva() != null && !req.claveNueva().isBlank()) {
            if (req.claveActual() == null || !passwordEncoder.matches(req.claveActual(), u.getClave())) {
                throw ApiException.badRequest("La contraseña actual no es correcta");
            }
            u.setClave(passwordEncoder.encode(req.claveNueva()));
            // Al cambiar la contraseña se cierran las demás sesiones abiertas
            refreshTokenService.revocarTodos(u.getId());
        }
        return UsuarioResponse.from(u);
    }

    private AuthResponse emitir(Usuario u) {
        return new AuthResponse(jwtService.generar(u), refreshTokenService.crear(u), "Bearer",
                jwtService.getExpiracionSegundos(), UsuarioResponse.from(u));
    }

    private Usuario obtener(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> ApiException.notFound("Usuario no encontrado"));
    }
}
