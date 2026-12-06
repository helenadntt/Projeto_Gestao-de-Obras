package br.com.gestaoobras.api.service.storage;

import br.com.gestaoobras.api.exception.BusinessRuleException;
import br.com.gestaoobras.api.exception.ResourceNotFoundException;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.net.URI;

/**
 * Armazenamento S3-compatível para produção (Cloudflare R2, AWS S3, MinIO, Backblaze B2).
 * Ativado com {@code STORAGE_TYPE=s3}. Necessário em hosts com disco efêmero
 * (Render, Railway, Fly.io sem volume), onde arquivos locais somem a cada deploy.
 *
 * <p>Cloudflare R2: endpoint {@code https://<account_id>.r2.cloudflarestorage.com}, região {@code auto}.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
public class S3FileStorageService implements FileStorageService {

    private final S3Client client;
    private final String bucket;

    public S3FileStorageService(
            @Value("${app.storage.s3.endpoint:}") String endpoint,
            @Value("${app.storage.s3.region:auto}") String region,
            @Value("${app.storage.s3.bucket:}") String bucket,
            @Value("${app.storage.s3.access-key:}") String accessKey,
            @Value("${app.storage.s3.secret-key:}") String secretKey) {
        if (!StringUtils.hasText(bucket) || !StringUtils.hasText(accessKey) || !StringUtils.hasText(secretKey)) {
            throw new IllegalStateException(
                    "STORAGE_TYPE=s3 exige S3_BUCKET, S3_ACCESS_KEY e S3_SECRET_KEY configurados.");
        }
        this.bucket = bucket;
        var builder = S3Client.builder()
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                // R2 só aceita "auto"; o SDK aceita qualquer string como região customizada.
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        if (StringUtils.hasText(endpoint)) {
            builder.endpointOverride(URI.create(endpoint));
        }
        this.client = builder.build();
        log.info("Storage S3-compatível ativo (bucket={}, endpoint={})", bucket,
                StringUtils.hasText(endpoint) ? endpoint : "AWS padrão");
    }

    @Override
    public String store(String prefix, String originalFilename, byte[] content) {
        String storageKey = StorageKeys.newKey(prefix, originalFilename);
        try {
            client.putObject(b -> b.bucket(bucket).key(storageKey), RequestBody.fromBytes(content));
            return storageKey;
        } catch (SdkException ex) {
            throw new BusinessRuleException("Falha ao salvar arquivo no armazenamento: " + ex.getMessage());
        }
    }

    @Override
    public byte[] load(String storageKey) {
        StorageKeys.requireSafe(storageKey);
        try {
            return client.getObjectAsBytes(b -> b.bucket(bucket).key(storageKey)).asByteArray();
        } catch (NoSuchKeyException ex) {
            throw new ResourceNotFoundException("Arquivo físico não encontrado no armazenamento.");
        } catch (SdkException ex) {
            throw new BusinessRuleException("Falha ao ler arquivo do armazenamento: " + ex.getMessage());
        }
    }

    @Override
    public void delete(String storageKey) {
        StorageKeys.requireSafe(storageKey);
        try {
            client.deleteObject(b -> b.bucket(bucket).key(storageKey));
        } catch (SdkException ex) {
            log.warn("Não foi possível remover arquivo {} do bucket: {}", storageKey, ex.getMessage());
        }
    }

    @PreDestroy
    void close() {
        client.close();
    }
}
