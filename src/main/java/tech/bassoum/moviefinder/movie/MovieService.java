package tech.bassoum.moviefinder.movie;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import tech.bassoum.moviefinder.config.TmdbProperties;
import tech.bassoum.moviefinder.movie.dto.MovieDetailsResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSearchResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSummaryResponse;
import tech.bassoum.moviefinder.tmdb.TmdbClient;
import tech.bassoum.moviefinder.tmdb.TmdbUnavailableException;
import tech.bassoum.moviefinder.tmdb.dto.TmdbMovieDetails;
import tech.bassoum.moviefinder.tmdb.dto.TmdbMovieSummary;
import tech.bassoum.moviefinder.tmdb.dto.TmdbSearchResponse;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Recherche via TMDB + cache MySQL.
 * Les appels HTTP sont faits hors transaction ; une panne du cache ne casse jamais la réponse.
 */
@Slf4j
@Service
public class MovieService {

    private final TmdbClient tmdbClient;
    private final MovieRepository repository;
    private final MovieMapper mapper;
    private final Duration cacheTtl;
    private final Clock clock;

    public MovieService(TmdbClient tmdbClient, MovieRepository repository, MovieMapper mapper,
                        TmdbProperties props, Clock clock) {
        this.tmdbClient = tmdbClient;
        this.repository = repository;
        this.mapper = mapper;
        this.cacheTtl = props.cacheTtl();
        this.clock = clock;
    }

    public MovieSearchResponse search(String query, Integer year, int page) {
        TmdbSearchResponse tmdb = tmdbClient.searchMovies(query.trim(), year, page);
        cacheSummaries(tmdb.results());

        List<MovieSummaryResponse> results = tmdb.results().stream().map(mapper::toSummary).toList();
        return new MovieSearchResponse(tmdb.page(), tmdb.totalPages(), tmdb.totalResults(), results);
    }

    public MovieDetailsResponse getDetails(long id) {
        Optional<Movie> cached = findCached(id);
        if (cached.isPresent() && isFresh(cached.get())) {
            return mapper.toDetails(cached.get());
        }

        TmdbMovieDetails details;
        try {
            details = tmdbClient.getMovie(id);
        } catch (TmdbUnavailableException e) {
            // Mode dégradé : on sert une version périmée plutôt qu'une erreur.
            if (cached.isPresent() && cached.get().getDetailsFetchedAt() != null) {
                log.info("TMDB indisponible, film {} servi depuis le cache périmé", id);
                return mapper.toDetails(cached.get());
            }
            throw e;
        }

        Movie movie = cached.orElseGet(() -> new Movie(id));
        mapper.applyDetails(movie, details);
        movie.setDetailsFetchedAt(clock.instant());
        save(movie);
        return mapper.toDetails(movie);
    }

    private boolean isFresh(Movie movie) {
        Instant fetchedAt = movie.getDetailsFetchedAt();
        return fetchedAt != null && fetchedAt.plus(cacheTtl).isAfter(clock.instant());
    }

    private Optional<Movie> findCached(long id) {
        try {
            return repository.findById(id);
        } catch (DataAccessException e) {
            log.warn("Lecture du cache impossible pour le film {} : {}", id, e.getMessage());
            return Optional.empty();
        }
    }

    private void cacheSummaries(List<TmdbMovieSummary> summaries) {
        if (summaries.isEmpty()) {
            return;
        }
        try {
            List<Long> ids = summaries.stream().map(TmdbMovieSummary::id).toList();
            Map<Long, Movie> existing = repository.findAllById(ids).stream()
                    .collect(Collectors.toMap(Movie::getId, Function.identity()));
            List<Movie> toSave = summaries.stream().map(s -> {
                Movie movie = existing.getOrDefault(s.id(), new Movie(s.id()));
                mapper.applySummary(movie, s);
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
}
