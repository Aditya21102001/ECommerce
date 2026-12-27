package com.example.demo.config;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.Enums.Role;
import com.example.demo.service.UserService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AppConfig implements WebMvcConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(AppConfig.class);

    private final Path storageRoot;

    public AppConfig(
            @Value("${shopsphere.storage.product-images-dir:uploads/product-images}") String storageDirectory) {
        this.storageRoot = Path.of(storageDirectory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storageRoot);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not initialize product image storage directory", exception);
        }
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/media/product-images/**")
                .addResourceLocations(storageRoot.toUri().toString())
                .setCachePeriod(3600);
    }

    @Bean
    @ConditionalOnProperty(name = "shopsphere.bootstrap.admin.enabled", havingValue = "true")
    public ApplicationRunner adminBootstrapRunner(
            UserService userService,
            PasswordEncoder passwordEncoder,
            @Value("${shopsphere.bootstrap.admin.full-name:}") String fullName,
            @Value("${shopsphere.bootstrap.admin.email:}") String email,
            @Value("${shopsphere.bootstrap.admin.password:}") String password) {
        return args -> {
            if (userService.existsByRole(Role.ADMIN)) {
                logger.info("Initial admin account already exists; bootstrap skipped");
                return;
            }
            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            if (fullName.isBlank()
                    || normalizedEmail.isBlank()
                    || password.length() < 8
                    || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalStateException(
                        "Admin bootstrap is enabled, but its name, email, or password is missing or invalid");
            }
            if (userService.existsByEmail(normalizedEmail)) {
                throw new IllegalStateException(
                        "Admin bootstrap email is already used by a non-admin account");
            }
            userService.save(new AppUser(
                    fullName.trim(), normalizedEmail, passwordEncoder.encode(password), Role.ADMIN));
            logger.info("Created initial admin account; disable admin bootstrap configuration");
        };
    }
}
