package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.dto.auth.UsuarioCreateDTO;
import br.com.gestaoobras.api.dto.auth.UsuarioResponseDTO;
import br.com.gestaoobras.api.dto.auth.UsuarioUpdateDTO;
import br.com.gestaoobras.api.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuários", description = "Gestão de usuários e perfis (somente ADMIN)")
public class UsuarioController {

    private final UsuarioService service;

    @GetMapping
    @Operation(summary = "Lista os usuários da empresa")
    public List<UsuarioResponseDTO> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um usuário")
    public UsuarioResponseDTO criar(@Valid @RequestBody UsuarioCreateDTO dto) {
        return service.criar(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza nome, perfil, status ou redefine a senha")
    public UsuarioResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioUpdateDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui um usuário")
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
