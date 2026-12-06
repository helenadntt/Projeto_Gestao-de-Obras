package br.com.gestaoobras.api.service.storage;

public interface FileStorageService {

    /** Armazena o arquivo sob um prefixo lógico (ex.: "obra-12", "empresa") e devolve a chave gerada. */
    String store(String prefix, String originalFilename, byte[] content);

    default String store(Long obraId, String originalFilename, byte[] content) {
        return store("obra-" + obraId, originalFilename, content);
    }

    byte[] load(String storageKey);

    void delete(String storageKey);
}
