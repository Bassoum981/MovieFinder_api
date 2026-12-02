package tech.bassoum.moviefinder.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuration de l'accès à TMDB, alimentée par les variables d'environnement.
 */
@Validated
@ConfigurationProperties(prefix = "moviefinder.tmdb")
public record TmdbProperties(
        @NotBlank String baseUrl,
        @NotBlank String imageBaseUrl,
        @NotBlank(message = "TMDB_API_TOKEN doit être défini") String apiToken,
        @NotBlank String language,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        @NotNull Duration cacheTtl
) {
}
