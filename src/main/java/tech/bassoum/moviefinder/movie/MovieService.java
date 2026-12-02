package tech.bassoum.moviefinder.movie;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import tech.bassoum.moviefinder.config.OmdbProperties;
import tech.bassoum.moviefinder.movie.dto.MovieDetailsResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSearchResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSummaryResponse;
import tech.bassoum.moviefinder.omdb.OmdbClient;
import tech.bassoum.moviefinder.omdb.OmdbUnavailableException;
import tech.bassoum.moviefinder.omdb.dto.OmdbMovieDetails;
import tech.bassoum.moviefinder.omdb.dto.OmdbSearchItem;
import tech.bassoum.moviefinder.omdb.dto.OmdbSearchResponse;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Recherche via OMDb + cache MySQL.
 * Les appels HTTP sont faits hors transaction ; une panne du cache ne casse jamais la réponse.
 */
@Slf4j
@Service
public class MovieService {

    /** OMDb renvoie au plus 10 résultats par page. */
    static final int OMDB_PAGE_SIZE = 10;

    private final OmdbClient omdbClient;
    private final MovieRepository repository;
    private final MovieMapper mapper;
    private final Duration cacheTtl;
    private final Clock clock;

    public MovieService(OmdbClient omdbClient, MovieRepository repository, MovieMapper mapper,
                        OmdbProperties props, Clock clock) {
        this.omdbClient = omdbClient;
        this.repository = repository;
        this.mapper = mapper;
        this.cacheTtl = props.cacheTtl();
        this.clock = clock;
    }

    public MovieSearchResponse search(String query, Integer year, int page) {
        OmdbSearchResponse omdb = omdbClient.searchMovies(query.trim(), year, page);
        List<OmdbSearchItem> items = omdb.search().stream()
                .filter(i -> MovieMapper.clean(i.imdbId()) != null)
                .toList();
        cacheSummaries(items);

        long totalResults = parseTotal(omdb.totalResults());
        int totalPages = (int) Math.ceil((double) totalResults / OMDB_PAGE_SIZE);
        List<MovieSummaryResponse> results = items.stream().map(mapper::toSummary).toList();
        return new MovieSearchResponse(page, totalPages, totalResults, results);
    }

    public MovieDetailsResponse getDetails(String imdbId) {
        Optional<Movie> cached = findCached(imdbId);
        if (cached.isPresent() && isFresh(cached.get())) {
            return mapper.toDetails(cached.get());
        }

        OmdbMovieDetails details;
        try {
            details = omdbClient.getMovie(imdbId);
        } catch (OmdbUnavailableException e) {
            // Mode dégradé : on sert une version périmée plutôt qu'une erreur.
            if (cached.isPresent() && cached.get().getDetailsFetchedAt() != null) {
                log.info("OMDb indisponible, film {} servi depuis le cache périmé", imdbId);
                return mapper.toDetails(cached.get());
            }
            throw e;
        }

        Movie movie = cached.orElseGet(() -> new Movie(imdbId));
        mapper.applyDetails(movie, details);
        movie.setDetailsFetchedAt(clock.instant());
        save(movie);
        return mapper.toDetails(movie);
    }

    private boolean isFresh(Movie movie) {
        Instant fetchedAt = movie.getDetailsFetchedAt();
        return fetchedAt != null && fetchedAt.plus(cacheTtl).isAfter(clock.instant());
    }

    private Optional<Movie> findCached(String imdbId) {
        try {
            return repository.findById(imdbId);
        } catch (DataAccessException e) {
            log.warn("Lecture du cache impossible pour le film {} : {}", imdbId, e.getMessage());
            return Optional.empty();
        }
    }

    private void cacheSummaries(List<OmdbSearchItem> items) {
        if (items.isEmpty()) {
            return;
        }
        try {
            // OMDb peut renvoyer un même film deux fois : dédoublonnage par id.
            Map<String, OmdbSearchItem> byId = items.stream()
                    .collect(Collectors.toMap(OmdbSearchItem::imdbId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
            Map<String, Movie> existing = repository.findAllById(byId.keySet()).stream()
                    .collect(Collectors.toMap(Movie::getId, Function.identity()));
            List<Movie> toSave = byId.values().stream().map(item -> {
                Movie movie = existing.getOrDefault(item.imdbId(), new Movie(item.imdbId()));
                mapper.applySummary(movie, item);
                return movie;
            }).toList();
            repository.saveAll(toSave);
        } catch (DataAccessException e) {
            // Concurrence (clé dupliquée) ou base indisponible : non bloquant pour la recherche.
            log.warn("Mise en cache des résultats de recherche ignorée : {}", e.getMessage());
        }
    }

    private void save(Movie movie) {
        try {
            repository.save(movie);
        } catch (DataAccessException e) {
            log.warn("Mise en cache du film {} ignorée : {}", movie.getId(), e.getMessage());
        }
    }

    private static long parseTotal(String value) {
        try {
            return value == null ? 0 : Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
