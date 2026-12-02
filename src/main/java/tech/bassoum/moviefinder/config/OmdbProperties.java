package tech.bassoum.moviefinder.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuration de l'accès à OMDb, alimentée par les variables d'environnement.
 */
@Validated
@ConfigurationProperties(prefix = "moviefinder.omdb")
public record OmdbProperties(
        @NotBlank String baseUrl,
        @NotBlank(message = "OMDB_API_KEY doit être défini") String apiKey,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        @NotNull Duration cacheTtl
) {
}
