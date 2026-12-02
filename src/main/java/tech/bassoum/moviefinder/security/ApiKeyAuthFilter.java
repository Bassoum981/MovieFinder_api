package tech.bassoum.moviefinder.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Objects;

/**
 * Authentifie la requête si le header X-API-Key correspond à une clé configurée.
 * Sans clé valide, la requête reste anonyme et Spring Security renvoie 401.
 */
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-API-Key";

    private final List<byte[]> validKeys;

    public ApiKeyAuthFilter(List<String> apiKeys) {
        this.validKeys = apiKeys.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(k -> !k.isEmpty())
                .map(k -> k.getBytes(StandardCharsets.UTF_8))
                .toList();
        if (validKeys.isEmpty()) {
            throw new IllegalStateException("Aucune clé API valide configurée (MOVIEFINDER_API_KEYS)");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String provided = request.getHeader(HEADER);
        if (provided != null && isValid(provided.trim())) {
            var auth = UsernamePasswordAuthenticationToken.authenticated(
                    "api-client", null, AuthorityUtils.createAuthorityList("ROLE_API_CLIENT"));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /** Comparaison en temps constant, sur toutes les clés, pour éviter les attaques temporelles. */
    private boolean isValid(String provided) {
        byte[] candidate = provided.getBytes(StandardCharsets.UTF_8);
        boolean match = false;
        for (byte[] key : validKeys) {
            match |= MessageDigest.isEqual(key, candidate);
        }
        return match;
    }
}
