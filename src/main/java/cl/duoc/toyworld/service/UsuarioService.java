package cl.duoc.toyworld.service;

import cl.duoc.toyworld.dto.UsuarioDtos.RolResponse;
import cl.duoc.toyworld.dto.UsuarioDtos.UsuarioRequest;
import cl.duoc.toyworld.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.toyworld.entity.Rol;
import cl.duoc.toyworld.entity.Usuario;
import cl.duoc.toyworld.exception.ApiException;
import cl.duoc.toyworld.repository.OrdenRepository;
import cl.duoc.toyworld.repository.RefreshTokenRepository;
import cl.duoc.toyworld.repository.RolRepository;
import cl.duoc.toyworld.repository.UsuarioRepository;
import cl.duoc.toyworld.validation.RunValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Mantenedor de usuarios (solo ADMIN). */
@Service
@RequiredArgsConstructor
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final OrdenRepository ordenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByIdAsc().stream().map(UsuarioResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(Long id) {
        return UsuarioResponse.from(obtener(id));
    }

    @Transactional(readOnly = true)
    public List<RolResponse> roles() {
        return rolRepository.findAll().stream().map(RolResponse::from).toList();
    }

    public UsuarioResponse crear(UsuarioRequest req) {
        if (req.clave() == null || req.clave().isBlank()) {
            throw ApiException.badRequest("La contraseña es obligatoria al crear un usuario");
        }
        String correo = Usuario.normalizarCorreo(req.correo());
        String run = RunValidator.normalizar(req.run());
        if (usuarioRepository.existsByCorreo(correo)) throw ApiException.conflict("Ya existe un usuario con ese correo");
        if (usuarioRepository.existsByRun(run)) throw ApiException.conflict("Ya existe un usuario con ese RUN");

        Usuario u = new Usuario();
        aplicar(u, req, correo, run);
        u.setClave(passwordEncoder.encode(req.clave()));
        return UsuarioResponse.from(usuarioRepository.save(u));
    }

    public UsuarioResponse actualizar(Long id, UsuarioRequest req, Long adminActualId) {
        Usuario u = obtener(id);
        String correo = Usuario.normalizarCorreo(req.correo());
        String run = RunValidator.normalizar(req.run());
        if (usuarioRepository.existsByCorreoAndIdNot(correo, id)) throw ApiException.conflict("Ya existe un usuario con ese correo");
        if (usuarioRepository.existsByRunAndIdNot(run, id)) throw ApiException.conflict("Ya existe un usuario con ese RUN");

        boolean quedaActivo = req.activo() == null || req.activo();
        boolean quedaAdmin = Rol.ADMIN.equals(req.rolNormalizado());
        if (id.equals(adminActualId) && (!quedaActivo || !quedaAdmin)) {
            throw ApiException.badRequest("No puedes quitarte el rol de administrador ni desactivar tu propia cuenta");
        }
        if (u.esAdmin() && u.isActivo() && (!quedaActivo || !quedaAdmin)
                && usuarioRepository.countByRol_NombreAndActivoTrue(Rol.ADMIN) <= 1) {
            throw ApiException.conflict("Debe quedar al menos un administrador activo");
        }

        aplicar(u, req, correo, run);
        if (req.clave() != null && !req.clave().isBlank()) {
            u.setClave(passwordEncoder.encode(req.clave()));
            refreshTokenRepository.revocarTodos(u.getId());
        }
        if (!u.isActivo()) {
            // Cuenta desactivada: sus sesiones se cierran de inmediato
            refreshTokenRepository.revocarTodos(u.getId());
        }
        return UsuarioResponse.from(u);
    }

    public void eliminar(Long id, Long adminActualId) {
        Usuario u = obtener(id);
        if (id.equals(adminActualId)) throw ApiException.badRequest("No puedes eliminar tu propia cuenta");
        if (ordenRepository.existsByUsuario_Id(id)) {
            throw ApiException.conflict("El usuario tiene compras registradas; desactívalo en vez de eliminarlo");
        }
        if (u.esAdmin() && usuarioRepository.countByRol_NombreAndActivoTrue(Rol.ADMIN) <= 1) {
            throw ApiException.conflict("Debe quedar al menos un administrador activo");
        }
        refreshTokenRepository.borrarDeUsuario(id);
        usuarioRepository.delete(u);
    }

    private void aplicar(Usuario u, UsuarioRequest req, String correo, String run) {
        u.setRun(run);
        u.setNombre(req.nombre().trim());
        u.setApellidos(req.apellidos().trim());
        u.setCorreo(correo);
        u.setRol(rolRepository.findByNombre(req.rolNormalizado()).orElseThrow());
        u.setActivo(req.activo() == null || req.activo());
        u.setTelefono(req.telefono() == null ? null : req.telefono().trim());
        if (req.direccion() != null) u.setDireccion(req.direccion().toEntity());
    }

    private Usuario obtener(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> ApiException.notFound("Usuario no encontrado"));
    }
}
