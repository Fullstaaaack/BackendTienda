package cl.duoc.toyworld.security;

import cl.duoc.toyworld.entity.Rol;

/** Usuario de la petición actual. En los controladores se obtiene con @AuthenticationPrincipal. */
public record UsuarioAutenticado(Long id, String correo, String rol) {
    public boolean esAdmin() {
        return Rol.ADMIN.equals(rol);
    }
}
