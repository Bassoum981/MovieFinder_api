package tech.bassoum.moviefinder.movie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import tech.bassoum.moviefinder.config.TmdbProperties;
import tech.bassoum.moviefinder.movie.dto.MovieDetailsResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSearchResponse;
import tech.bassoum.moviefinder.tmdb.TmdbClient;
import tech.bassoum.moviefinder.tmdb.TmdbUnavailableException;
import tech.bassoum.moviefinder.tmdb.dto.TmdbMovieDetails;
import tech.bassoum.moviefinder.tmdb.dto.TmdbMovieSummary;
import tech.bassoum.moviefinder.tmdb.dto.TmdbSearchResponse;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MovieServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");

    private TmdbClient tmdbClient;
    private MovieRepository repository;
    private MovieService service;

    @BeforeEach
    void setUp() {
        tmdbClient = mock(TmdbClient.class);
        repository = mock(MovieRepository.class);
        TmdbProperties props = new TmdbProperties("https://api.test", "https://img.test/w500", "token", "fr-FR",
                Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofDays(7));
        service = new MovieService(tmdbClient, repository, new MovieMapper(props), props,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void search_mapsTmdbResultsAndCachesThem() {
        var summary = new TmdbMovieSummary(27205, "Inception", "Inception", "Un voleur...", "2010-07-15", "/p.jpg", 8.4);
        when(tmdbClient.searchMovies("inception", 2010, 1))
                .thenReturn(new TmdbSearchResponse(1, List.of(summary), 1, 1));

        MovieSearchResponse result = service.search("  inception ", 2010, 1);

        assertThat(result.totalResults()).isEqualTo(1);
        assertThat(result.results()).singleElement().satisfies(m -> {
            assertThat(m.id()).isEqualTo(27205);
            assertThat(m.releaseDate()).isEqualTo(LocalDate.of(2010, 7, 15));
            assertThat(m.posterUrl()).isEqualTo("https://img.test/w500/p.jpg");
        });
        verify(repository).saveAll(anyIterable());
    }

    @Test
    void search_stillAnswersWhenCacheFails() {
        var summary = new TmdbMovieSummary(1, "Film", null, "", "", null, null);
        when(tmdbClient.searchMovies(any(), any(), any(Integer.class)))
                .thenReturn(new TmdbSearchResponse(1, List.of(summary), 1, 1));
        when(repository.findAllById(anyIterable())).thenThrow(new DataIntegrityViolationException("dup"));

        MovieSearchResponse result = service.search("film", null, 1);

        assertThat(result.results()).singleElement().satisfies(m -> {
            assertThat(m.releaseDate()).isNull();
            assertThat(m.posterUrl()).isNull();
        });
    }

    @Test
    void getDetails_returnsFreshCacheWithoutCallingTmdb() {
        Movie cached = detailedMovie(NOW.minus(Duration.ofDays(1)));
        when(repository.findById(42L)).thenReturn(Optional.of(cached));

        MovieDetailsResponse result = service.getDetails(42);

        assertThat(result.title()).isEqualTo("Cached");
        assertThat(result.genres()).containsExactly("Action", "Drame");
        verify(tmdbClient, never()).getMovie(anyLong());
    }

    @Test
    void getDetails_refreshesStaleCacheFromTmdb() {
        when(repository.findById(42L)).thenReturn(Optional.of(detailedMovie(NOW.minus(Duration.ofDays(30)))));
        when(tmdbClient.getMovie(42)).thenReturn(new TmdbMovieDetails(42, "Fresh", "Fresh", "o", "2020-01-01",
                "/f.jpg", 7.0, 120, List.of(new TmdbMovieDetails.Genre(1, "Comédie")), "tt0000042"));

        MovieDetailsResponse result = service.getDetails(42);

        assertThat(result.title()).isEqualTo("Fresh");
        assertThat(result.runtimeMinutes()).isEqualTo(120);
        assertThat(result.genres()).containsExactly("Comédie");
        verify(repository).save(any(Movie.class));
    }

    @Test
    void getDetails_servesStaleCacheWhenTmdbIsDown() {
        when(repository.findById(42L)).thenReturn(Optional.of(detailedMovie(NOW.minus(Duration.ofDays(30)))));
        when(tmdbClient.getMovie(42)).thenThrow(new TmdbUnavailableException("down", false, null));

        assertThat(service.getDetails(42).title()).isEqualTo("Cached");
    }

    @Test
    void getDetails_propagatesTmdbErrorWithoutCache() {
        when(repository.findById(42L)).thenReturn(Optional.empty());
        when(tmdbClient.getMovie(42)).thenThrow(new MovieNotFoundException(42));

        assertThatThrownBy(() -> service.getDetails(42)).isInstanceOf(MovieNotFoundException.class);
    }

    private static Movie detailedMovie(Instant fetchedAt) {
        Movie movie = new Movie(42L);
        movie.setTitle("Cached");
        movie.setGenres("Action,Drame");
        movie.setDetailsFetchedAt(fetchedAt);
        return movie;
    }
}
