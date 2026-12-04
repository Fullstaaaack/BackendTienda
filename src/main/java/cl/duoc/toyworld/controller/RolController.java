package cl.duoc.toyworld.controller;

import cl.duoc.toyworld.dto.UsuarioDtos.RolResponse;
import cl.duoc.toyworld.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RolController {

    private final UsuarioService usuarioService;

    @Operation(summary = "Listar roles [ADMIN]", description = "ADMIN y CLIENTE.")
    @GetMapping
    public List<RolResponse> listar() {
        return usuarioService.roles();
    }
}
