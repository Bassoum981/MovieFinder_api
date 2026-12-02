package tech.bassoum.moviefinder.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tech.bassoum.moviefinder.security.ApiKeyAuthFilter;

/**
 * Documentation OpenAPI : bouton "Authorize" de Swagger UI branché sur le header X-API-Key.
 */
@Configuration
public class OpenApiConfig {

    private static final String API_KEY_SCHEME = "apiKey";

    @Bean
    OpenAPI movieFinderOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MovieFinder API")
                        .version("v1")
                        .description("Recherche de films (données TMDB, cache MySQL)."))
                .components(new Components().addSecuritySchemes(API_KEY_SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER)
                        .name(ApiKeyAuthFilter.HEADER)))
                .addSecurityItem(new SecurityRequirement().addList(API_KEY_SCHEME));
    }
}
