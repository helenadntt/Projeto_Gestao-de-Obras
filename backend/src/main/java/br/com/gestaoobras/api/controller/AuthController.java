package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.dto.auth.AlterarSenhaDTO;
import br.com.gestaoobras.api.dto.auth.LoginRequestDTO;
import br.com.gestaoobras.api.dto.auth.LoginResponseDTO;
import br.com.gestaoobras.api.dto.auth.UsuarioResponseDTO;
import br.com.gestaoobras.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação", description = "Login com JWT e dados do usuário logado")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Autentica com e-mail e senha e devolve um token JWT")
    public LoginResponseDTO login(@Valid @RequestBody LoginRequestDTO dto, HttpServletRequest request) {
        // Atrás de proxy (Render/Railway), configure server.forward-headers-strategy=framework para obter o IP real.
        return authService.login(dto, request.getRemoteAddr());
    }

    @GetMapping("/me")
    @Operation(summary = "Dados do usuário autenticado")
    public UsuarioResponseDTO me() {
        return authService.usuarioAtual();
    }

    @PutMapping("/senha")
    @Operation(summary = "Altera a própria senha e encerra as outras sessões")
    public LoginResponseDTO alterarSenha(@Valid @RequestBody AlterarSenhaDTO dto) {
        return authService.alterarSenha(dto);
    }
}
