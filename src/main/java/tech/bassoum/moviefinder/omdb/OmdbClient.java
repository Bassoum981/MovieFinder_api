package tech.bassoum.moviefinder.omdb;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;
import tech.bassoum.moviefinder.config.OmdbProperties;
import tech.bassoum.moviefinder.movie.MovieNotFoundException;
import tech.bassoum.moviefinder.omdb.dto.OmdbMovieDetails;
import tech.bassoum.moviefinder.omdb.dto.OmdbSearchResponse;

import java.net.URI;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Client HTTP OMDb (https://www.omdbapi.com). Authentification par paramètre {@code apikey}.
 * Ne jamais journaliser d'URL ni de message d'exception brut : ils contiennent la clé.
 */
@Slf4j
@Component
public class OmdbClient {

    /** Erreurs OMDb qui signifient simplement "aucun résultat". */
    private static final Set<String> NO_RESULT_ERRORS = Set.of("movie not found!", "too many results.");
    private static final Set<String> NOT_FOUND_ERRORS =
            Set.of("movie not found!", "incorrect imdb id.", "error getting data.");
    private static final String RATE_LIMIT_ERROR = "request limit reached!";

    private final RestClient restClient;
    private final String apiKey;

    public OmdbClient(RestClient omdbRestClient, OmdbProperties props) {
        this.restClient = omdbRestClient;
        this.apiKey = props.apiKey();
    }

    /** Recherche de films ; une recherche sans résultat renvoie une réponse vide, pas une erreur. */
    public OmdbSearchResponse searchMovies(String query, Integer year, int page) {
        OmdbSearchResponse body = call("search", uri -> uri
                .queryParam("s", query)
                .queryParam("type", "movie")
                .queryParam("page", page)
                .queryParamIfPresent("y", Optional.ofNullable(year))
                .build(), OmdbSearchResponse.class);

        if (body.isSuccess()) {
            return body;
        }
        if (NO_RESULT_ERRORS.contains(normalize(body.error()))) {
            return new OmdbSearchResponse(null, "0", "False", body.error());
        }
        throw failure("search", body.error());
    }

    public OmdbMovieDetails getMovie(String imdbId) {
        OmdbMovieDetails body = call("details", uri -> uri
                .queryParam("i", imdbId)
                .queryParam("plot", "full")
                .build(), OmdbMovieDetails.class);

        if (body.isSuccess()) {
            return body;
        }
        if (NOT_FOUND_ERRORS.contains(normalize(body.error()))) {
            throw new MovieNotFoundException(imdbId);
        }
        throw failure("details", body.error());
    }

    private <T> T call(String operation, Function<UriBuilder, URI> uri, Class<T> type) {
        Supplier<T> request = () -> restClient.get()
                .uri(builder -> uri.apply(builder.path("/").queryParam("apikey", apiKey)))
                .retrieve()
                .body(type);
        try {
            T body = request.get();
            if (body == null) {
                throw new OmdbUnavailableException("Réponse OMDb vide (" + operation + ")", false);
            }
            return body;
        } catch (RestClientResponseException e) {
            // OMDb renvoie 401 pour une clé invalide ou un quota atteint, avec le détail dans le corps JSON.
            if (e.getStatusCode().value() == 403) {
                log.warn("Requête OMDb refusée ({}) : HTTP 403", operation);
                throw new OmdbRejectedRequestException();
            }
            String responseBody = e.getResponseBodyAsString();
            if (responseBody.toLowerCase().contains(RATE_LIMIT_ERROR)) {
                throw failure(operation, RATE_LIMIT_ERROR);
            }
            log.warn("Erreur OMDb {} : HTTP {}", operation, e.getStatusCode().value());
            throw new OmdbUnavailableException("OMDb a répondu HTTP " + e.getStatusCode().value(), false);
        } catch (ResourceAccessException e) {
            log.warn("OMDb injoignable ({}) : {}", operation, rootCauseName(e));
            throw new OmdbUnavailableException("OMDb injoignable", false);
        } catch (RestClientException e) {
            log.error("Réponse OMDb illisible ({}) : {}", operation, rootCauseName(e));
            throw new OmdbUnavailableException("Réponse OMDb invalide", false);
        }
    }

    private OmdbUnavailableException failure(String operation, String error) {
        boolean rateLimited = RATE_LIMIT_ERROR.equals(normalize(error));
        if (rateLimited) {
            log.warn("Quota OMDb atteint ({})", operation);
        } else {
            log.error("Erreur OMDb ({}) : {}", operation, error);
        }
        return new OmdbUnavailableException("Erreur OMDb : " + error, rateLimited);
    }

    private static String normalize(String error) {
        return error == null ? "" : error.trim().toLowerCase();
    }

    private static String rootCauseName(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getClass().getSimpleName();
    }
}
