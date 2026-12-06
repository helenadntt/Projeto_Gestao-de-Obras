package br.com.gestaoobras.api.service;

import br.com.gestaoobras.api.domain.entity.ConfiguracaoAparencia;
import br.com.gestaoobras.api.dto.configuracao.AparenciaResponseDTO;
import br.com.gestaoobras.api.dto.configuracao.AparenciaUpdateDTO;
import br.com.gestaoobras.api.exception.BusinessRuleException;
import br.com.gestaoobras.api.exception.ResourceNotFoundException;
import br.com.gestaoobras.api.repository.ConfiguracaoAparenciaRepository;
import br.com.gestaoobras.api.service.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class AparenciaService {

    /** Logo pequeno o suficiente para sidebar e cabeçalho do PDF. */
    static final long LOGO_MAX_BYTES = 2L * 1024 * 1024;

    private final ConfiguracaoAparenciaRepository repository;
    private final FileStorageService storageService;

    public record Logo(byte[] conteudo, String mimeType) {}

    @Transactional(readOnly = true)
    public AparenciaResponseDTO obter() {
        return toDto(carregar());
    }

    @Transactional
    public AparenciaResponseDTO atualizar(AparenciaUpdateDTO dto) {
        ConfiguracaoAparencia config = carregar();
        config.setNomeEmpresa(dto.nomeEmpresa().trim());
        config.setCorPrimaria(dto.corPrimaria().toUpperCase());
        config.setTemaPadrao(dto.temaPadrao());
        return toDto(repository.saveAndFlush(config));
    }

    @Transactional
    public AparenciaResponseDTO salvarLogo(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new BusinessRuleException("Selecione uma imagem para o logo.");
        }
        if (arquivo.getSize() > LOGO_MAX_BYTES) {
            throw new BusinessRuleException("O logo deve ter no máximo 2 MB.");
        }
        byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException ex) {
            throw new BusinessRuleException("Não foi possível ler a imagem enviada.");
        }
        // Valida pelo conteúdo real (assinatura do arquivo), não pelo Content-Type informado pelo cliente.
        // SVG fica de fora de propósito: pode conter scripts e seria servido pela origem da API.
        String mime = detectarMimeImagem(bytes);
        if (mime == null) {
            throw new BusinessRuleException("Formato de logo não suportado. Use PNG, JPG ou WEBP.");
        }

        ConfiguracaoAparencia config = carregar();
        String anterior = config.getLogoStorageKey();
        String extensao = switch (mime) {
            case "image/png" -> "logo.png";
            case "image/jpeg" -> "logo.jpg";
            default -> "logo.webp";
        };
        config.setLogoStorageKey(storageService.store("empresa", extensao, bytes));
        config.setLogoMimeType(mime);
        AparenciaResponseDTO resposta = toDto(repository.saveAndFlush(config));
        if (anterior != null) {
            storageService.delete(anterior);
        }
        return resposta;
    }

    @Transactional
    public AparenciaResponseDTO removerLogo() {
        ConfiguracaoAparencia config = carregar();
        String anterior = config.getLogoStorageKey();
        config.setLogoStorageKey(null);
        config.setLogoMimeType(null);
        AparenciaResponseDTO resposta = toDto(repository.saveAndFlush(config));
        if (anterior != null) {
            storageService.delete(anterior);
        }
        return resposta;
    }

    @Transactional(readOnly = true)
    public Logo carregarLogo() {
        ConfiguracaoAparencia config = carregar();
        if (config.getLogoStorageKey() == null) {
            throw new ResourceNotFoundException("A empresa ainda não possui logo cadastrado.");
        }
        return new Logo(storageService.load(config.getLogoStorageKey()), config.getLogoMimeType());
    }

    /** Logo para uso interno (ex.: PDF do cliente); devolve null se ausente ou ilegível. */
    @Transactional(readOnly = true)
    public Logo carregarLogoOpcional() {
        try {
            return carregarLogo();
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private ConfiguracaoAparencia carregar() {
        return repository.findById(ConfiguracaoAparencia.ID_UNICO)
                .orElseThrow(() -> new ResourceNotFoundException("Configuração de aparência não encontrada."));
    }

    private AparenciaResponseDTO toDto(ConfiguracaoAparencia c) {
        return new AparenciaResponseDTO(
                c.getNomeEmpresa(),
                c.getCorPrimaria(),
                c.getTemaPadrao(),
                c.getLogoStorageKey() != null,
                c.getUpdatedAt() != null ? c.getUpdatedAt().toInstant().toEpochMilli() : 0L
        );
    }

    static String detectarMimeImagem(byte[] b) {
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
