package br.com.gestaoobras.api.service.storage;

import br.com.gestaoobras.api.exception.BusinessRuleException;

import java.util.UUID;

/**
 * Geração e validação de chaves de armazenamento compartilhada entre
 * as implementações local e S3-compatível.
 */
final class StorageKeys {

    private StorageKeys() {
    }

    static String newKey(String prefix, String originalFilename) {
        if (prefix == null || !prefix.matches("[a-z0-9-]{1,40}")) {
            throw new BusinessRuleException("Prefixo de armazenamento inválido.");
        }
        return prefix + "/" + UUID.randomUUID() + extractSafeExtension(originalFilename);
    }

    static void requireSafe(String storageKey) {
        if (storageKey == null || storageKey.isBlank()
                || storageKey.contains("..") || storageKey.startsWith("/") || storageKey.contains("\\")) {
            throw new BusinessRuleException("Caminho de arquivo inválido.");
        }
    }

    static String extractSafeExtension(String filename) {
        if (filename == null) {
            return ".bin";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return ".bin";
        }
        String ext = filename.substring(dot).toLowerCase().replaceAll("[^a-z0-9.]", "");
        return ext.length() > 10 ? ".bin" : ext;
    }
}
