package br.com.estante.config;

import br.com.estante.entity.User;
import br.com.estante.entity.enums.Role;
import br.com.estante.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.username:}")
    private String adminUsername;

    @Value("${admin.email:}")
    private String adminEmail;

    @Value("${admin.password:}")
    private String adminPassword;

    @Value("${admin.display-name:Administrador}")
    private String adminDisplayName;

    @Override
    public void run(String... args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        if (adminUsername.isBlank() || adminEmail.isBlank() || adminPassword.isBlank()) {
            log.warn("Nenhum ADMIN encontrado e variáveis ADMIN_USERNAME/ADMIN_EMAIL/ADMIN_PASSWORD não configuradas.");
            return;
        }

        if (adminPassword.length() < 8) {
            log.warn("ADMIN_PASSWORD precisa ter pelo menos 8 caracteres. Admin inicial não criado.");
            return;
        }

        if (userRepository.existsByUsername(adminUsername.trim()) || userRepository.existsByEmail(adminEmail.trim())) {
            log.warn("ADMIN_USERNAME ou ADMIN_EMAIL já está em uso por outra conta. Admin inicial não criado.");
            return;
        }

        String displayName = adminDisplayName.isBlank() ? adminUsername.trim() : adminDisplayName.trim();

        User admin = User.builder()
                .username(adminUsername.trim())
                .email(adminEmail.trim())
                .passwordHash(passwordEncoder.encode(adminPassword))
                .displayName(displayName)
                .role(Role.ADMIN)
                .enabled(true)
                .build();

        userRepository.save(admin);
        log.info("Primeiro administrador '{}' criado com sucesso.", admin.getUsername());
    }
}