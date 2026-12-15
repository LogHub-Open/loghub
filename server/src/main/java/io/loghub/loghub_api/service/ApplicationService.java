package io.loghub.loghub_api.service;

import io.loghub.loghub_api.entity.ApplicationEntity;
import io.loghub.loghub_api.repository.ApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/** Aplicações e suas chaves de ingestão. Só o SHA-256 da chave vai para o banco. */
@Service
public class ApplicationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ApplicationRepository repository;

    public ApplicationService(ApplicationRepository repository) {
        this.repository = repository;
    }

    /** 32 bytes aleatórios em base64url. Também usado para a senha gerada do admin. */
    public static String randomSecret() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // SHA-256 sem salt basta: a chave é aleatória (256 bits), e a busca precisa ser pelo hash.
    static String hash(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Cria a aplicação e devolve a chave em claro, que não pode ser recuperada depois. */
    @Transactional
    public String create(String name, String key) {
        ApplicationEntity app = new ApplicationEntity();
        app.setName(name);
        app.setKeyHash(hash(key));
        repository.save(app);
        return key;
    }

    @Transactional
    public String create(String name) {
        return create(name, "lh_" + randomSecret());
    }

    /** Aplicação dona da chave, se a chave existir e não estiver revogada. */
    @Transactional(readOnly = true)
    public Optional<ApplicationEntity> findActiveByKey(String key) {
        return repository.findByKeyHashAndRevokedAtIsNull(hash(key));
    }
}
