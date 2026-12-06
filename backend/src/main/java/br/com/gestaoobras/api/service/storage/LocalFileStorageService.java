package br.com.gestaoobras.api.service.storage;

import br.com.gestaoobras.api.exception.BusinessRuleException;
import br.com.gestaoobras.api.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Service
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService implements FileStorageService {

    private final Path rootDir;

    public LocalFileStorageService(@Value("${app.storage.local-dir:./uploads}") String localDir) {
        this.rootDir = Paths.get(localDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(String prefix, String originalFilename, byte[] content) {
        String storageKey = StorageKeys.newKey(prefix, originalFilename);
        Path target = resolveSafePath(storageKey);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
            return storageKey;
        } catch (IOException ex) {
            throw new BusinessRuleException("Falha ao salvar arquivo no armazenamento: " + ex.getMessage());
        }
    }

    @Override
    public byte[] load(String storageKey) {
        Path target = resolveSafePath(storageKey);
        if (!Files.exists(target)) {
            throw new ResourceNotFoundException("Arquivo físico não encontrado no armazenamento.");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new BusinessRuleException("Falha ao ler arquivo do armazenamento: " + ex.getMessage());
        }
    }

    @Override
    public void delete(String storageKey) {
        Path target = resolveSafePath(storageKey);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            log.warn("Não foi possível remover arquivo físico {}: {}", storageKey, ex.getMessage());
        }
    }

    private Path resolveSafePath(String storageKey) {
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new BusinessRuleException("Caminho de arquivo inválido.");
        }
        return resolved;
    }

}
