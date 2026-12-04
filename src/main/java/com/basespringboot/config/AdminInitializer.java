package com.basespringboot.config;

import com.basespringboot.entity.AppUser;
import com.basespringboot.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * S'exécute une fois au démarrage de l'application.
 * L'inscription ne crée que des comptes USER : sans ce fichier, personne ne pourrait
 * créer de produit. Comme la base est vidée à chaque lancement (create-drop),
 * on recrée le compte admin à chaque démarrage s'il n'existe pas.
 */
@Component
public class AdminInitializer implements CommandLineRunner {

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public AdminInitializer(AppUserRepository repository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.admin.username}") String adminUsername,
                            @Value("${app.admin.password}") String adminPassword) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (!repository.existsByUsername(adminUsername)) {
            AppUser admin = new AppUser();
            admin.setUsername(adminUsername);
            admin.setPassword(passwordEncoder.encode(adminPassword)); // on stocke le hash
            admin.setRole("ADMIN");
            repository.save(admin);
        }
    }
}
