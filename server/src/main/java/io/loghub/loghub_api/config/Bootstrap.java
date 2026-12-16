package io.loghub.loghub_api.config;

import io.loghub.loghub_api.entity.UserEntity;
import io.loghub.loghub_api.repository.ApplicationRepository;
import io.loghub.loghub_api.repository.UserRepository;
import io.loghub.loghub_api.service.ApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Primeiro boot: cria o admin e a aplicação "default". Credencial gerada aparece só aqui, no log,
 * uma vez; o banco guarda só o hash. LOGHUB_ADMIN_PASSWORD, se definida, vale a cada boot.
 */
@Component
public class Bootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(Bootstrap.class);

    private final UserRepository users;
    private final ApplicationRepository applicationRepository;
    private final ApplicationService applications;
    private final String adminUsername;
    private final String adminPassword;
    private final String defaultAppKey;

    public Bootstrap(UserRepository users, ApplicationRepository applicationRepository,
                     ApplicationService applications,
                     @Value("${loghub.admin.username}") String adminUsername,
                     @Value("${loghub.admin.password}") String adminPassword,
                     @Value("${loghub.default-app-key}") String defaultAppKey) {
        this.users = users;
        this.applicationRepository = applicationRepository;
        this.applications = applications;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.defaultAppKey = defaultAppKey;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // ponytail: um admin só. Mudar LOGHUB_ADMIN_USERNAME renomeia o mesmo usuário.
        UserEntity admin = users.findFirstByOrderByIdAsc().orElse(null);
        if (!adminPassword.isBlank()) {
            if (admin == null) {
                admin = new UserEntity();
            }
            admin.setUsername(adminUsername);
            admin.setPasswordHash(new BCryptPasswordEncoder().encode(adminPassword));
            users.save(admin);
        } else if (admin == null) {
            String password = ApplicationService.randomSecret();
            admin = new UserEntity();
            admin.setUsername(adminUsername);
            admin.setPasswordHash(new BCryptPasswordEncoder().encode(password));
            users.save(admin);
            log.warn("\n\n  LogHub admin criado. Login: {}  Senha: {}\n  Guarde agora: a senha não será mostrada de novo.\n",
                    adminUsername, password);
        }

        if (applicationRepository.count() == 0) {
            String key = defaultAppKey.isBlank()
                    ? applications.create("default")
                    : applications.create("default", defaultAppKey);
            log.warn("\n\n  Aplicação \"default\" criada. Chave de ingestão (X-API-KEY): {}\n  Guarde agora: a chave não será mostrada de novo.\n",
                    key);
        }
    }
}
