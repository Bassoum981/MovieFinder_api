package tech.bassoum.moviefinder.config;

import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Clés API autorisées (MOVIEFINDER_API_KEYS, séparées par des virgules).
 */
@Validated
@ConfigurationProperties(prefix = "moviefinder.security")
public record ApiSecurityProperties(
        @NotEmpty(message = "MOVIEFINDER_API_KEYS doit contenir au moins une clé") List<String> apiKeys
) {
}
