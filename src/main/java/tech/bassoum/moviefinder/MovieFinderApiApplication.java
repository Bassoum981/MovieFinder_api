package tech.bassoum.moviefinder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/**
 * L'authentification se fait uniquement par clé API (X-API-Key) : l'utilisateur
 * en mémoire par défaut de Spring Security (et son mot de passe loggé) est désactivé.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class MovieFinderApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(MovieFinderApiApplication.class, args);
    }

}
