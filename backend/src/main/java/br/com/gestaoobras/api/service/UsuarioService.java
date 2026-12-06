package br.com.gestaoobras.api.service;

import br.com.gestaoobras.api.domain.entity.Usuario;
import br.com.gestaoobras.api.domain.enums.PerfilUsuario;
import br.com.gestaoobras.api.dto.auth.UsuarioCreateDTO;
import br.com.gestaoobras.api.dto.auth.UsuarioResponseDTO;
import br.com.gestaoobras.api.dto.auth.UsuarioUpdateDTO;
import br.com.gestaoobras.api.exception.BusinessRuleException;
import br.com.gestaoobras.api.exception.ConflictException;
import br.com.gestaoobras.api.exception.ResourceNotFoundException;
import br.com.gestaoobras.api.repository.UsuarioRepository;
import br.com.gestaoobras.api.security.UsuarioAtual;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Gestão de usuários (restrita a ADMIN pela SecurityConfig). */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listar() {
        return repository.findAllByOrderByNomeAsc().stream().map(UsuarioResponseDTO::de).toList();
    }

    @Transactional
    public UsuarioResponseDTO criar(UsuarioCreateDTO dto) {
        String email = normalizarEmail(dto.email());
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Já existe um usuário com este e-mail.");
        }
        Usuario usuario = Usuario.builder()
                .nome(dto.nome().trim())
                .email(email)
                .senhaHash(passwordEncoder.encode(dto.senha()))
                .perfil(dto.perfil())
                .ativo(true)
                .build();
        return UsuarioResponseDTO.de(repository.save(usuario));
    }

    @Transactional
    public UsuarioResponseDTO atualizar(Long id, UsuarioUpdateDTO dto) {
        Usuario usuario = carregar(id);
        boolean rebaixaOuDesativaAdmin = usuario.isAdmin() && usuario.isAtivo()
                && (dto.perfil() != PerfilUsuario.ADMIN || !dto.ativo());
        if (rebaixaOuDesativaAdmin && repository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new BusinessRuleException("A empresa precisa de pelo menos um administrador ativo.");
        }
        boolean mudouAcesso = usuario.getPerfil() != dto.perfil() || usuario.isAtivo() != dto.ativo()
                || dto.novaSenha() != null;
        usuario.setNome(dto.nome().trim());
        usuario.setPerfil(dto.perfil());
        usuario.setAtivo(dto.ativo());
        if (dto.novaSenha() != null) {
            usuario.setSenhaHash(passwordEncoder.encode(dto.novaSenha()));
        }
        if (mudouAcesso) {
            usuario.invalidarSessoes();
        }
        return UsuarioResponseDTO.de(repository.save(usuario));
    }

    @Transactional
    public void excluir(Long id) {
        Usuario usuario = carregar(id);
        if (usuario.getId().equals(UsuarioAtual.obter().id())) {
            throw new BusinessRuleException("Você não pode excluir o próprio usuário.");
        }
        if (usuario.isAdmin() && usuario.isAtivo() && repository.countByPerfilAndAtivoTrue(PerfilUsuario.ADMIN) <= 1) {
            throw new BusinessRuleException("A empresa precisa de pelo menos um administrador ativo.");
        }
        repository.delete(usuario);
    }

    private Usuario carregar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado com id: " + id));
    }

    static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
