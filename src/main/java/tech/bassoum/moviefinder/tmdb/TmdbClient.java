package tech.bassoum.moviefinder.tmdb;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tech.bassoum.moviefinder.config.TmdbProperties;
import tech.bassoum.moviefinder.movie.MovieNotFoundException;
import tech.bassoum.moviefinder.tmdb.dto.TmdbMovieDetails;
import tech.bassoum.moviefinder.tmdb.dto.TmdbSearchResponse;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Client HTTP TMDB (API v3, authentification par Bearer token v4).
 */
@Slf4j
@Component
public class TmdbClient {

    private final RestClient restClient;
    private final TmdbProperties props;

    public TmdbClient(RestClient tmdbRestClient, TmdbProperties props) {
        this.restClient = tmdbRestClient;
        this.props = props;
    }

    public TmdbSearchResponse searchMovies(String query, Integer year, int page) {
        return call("search", () -> restClient.get()
                .uri(uri -> uri.path("/search/movie")
                        .queryParam("query", query)
                        .queryParam("page", page)
                        .queryParam("include_adult", false)
                        .queryParam("language", props.language())
                        .queryParamIfPresent("primary_release_year", Optional.ofNullable(year))
                        .build())
                .retrieve()
                .body(TmdbSearchResponse.class));
    }

    public TmdbMovieDetails getMovie(long tmdbId) {
        try {
            return call("details", () -> restClient.get()
                    .uri(uri -> uri.path("/movie/{id}")
                            .queryParam("language", props.language())
                            .build(tmdbId))
                    .retrieve()
                    .body(TmdbMovieDetails.class));
        } catch (TmdbNotFound e) {
            throw new MovieNotFoundException(tmdbId);
        }
    }

    private <T> T call(String operation, Supplier<T> request) {
        try {
            T body = request.get();
            if (body == null) {
                throw new TmdbUnavailableException("Réponse TMDB vide (" + operation + ")", false, null);
            }
            return body;
        } catch (RestClientResponseException e) {
            HttpStatus status = HttpStatus.resolve(e.getStatusCode().value());
            if (status == HttpStatus.NOT_FOUND) {
                throw new TmdbNotFound();
            }
            boolean rateLimited = status == HttpStatus.TOO_MANY_REQUESTS;
            log.warn("Erreur TMDB {} : HTTP {}", operation, e.getStatusCode().value());
            throw new TmdbUnavailableException("TMDB a répondu HTTP " + e.getStatusCode().value(), rateLimited, e);
        } catch (ResourceAccessException e) {
            log.warn("TMDB injoignable ({}) : {}", operation, e.getMessage());
            throw new TmdbUnavailableException("TMDB injoignable", false, e);
        } catch (RestClientException e) {
            log.error("Réponse TMDB illisible ({})", operation, e);
            throw new TmdbUnavailableException("Réponse TMDB invalide", false, e);
        }
    }

    /** Signal interne : ressource absente côté TMDB. */
    private static final class TmdbNotFound extends RuntimeException {
        TmdbNotFound() {
            super(null, null, false, false);
        }
    }
}
