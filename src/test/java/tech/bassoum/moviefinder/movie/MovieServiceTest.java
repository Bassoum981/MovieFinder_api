package tech.bassoum.moviefinder.movie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import tech.bassoum.moviefinder.config.OmdbProperties;
import tech.bassoum.moviefinder.movie.dto.MovieDetailsResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSearchResponse;
import tech.bassoum.moviefinder.omdb.OmdbClient;
import tech.bassoum.moviefinder.omdb.OmdbUnavailableException;
import tech.bassoum.moviefinder.omdb.dto.OmdbMovieDetails;
import tech.bassoum.moviefinder.omdb.dto.OmdbSearchItem;
import tech.bassoum.moviefinder.omdb.dto.OmdbSearchResponse;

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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MovieServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");
    private static final String ID = "tt1375666";

    private OmdbClient omdbClient;
    private MovieRepository repository;
    private MovieService service;

    @BeforeEach
    void setUp() {
        omdbClient = mock(OmdbClient.class);
        repository = mock(MovieRepository.class);
        OmdbProperties props = new OmdbProperties("https://omdb.test", "key",
                Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofDays(7));
        service = new MovieService(omdbClient, repository, new MovieMapper(), props, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void search_mapsOmdbResultsAndCachesThem() {
        var item = new OmdbSearchItem(ID, "Inception", "2010", "https://img.test/p.jpg");
        when(omdbClient.searchMovies("inception", 2010, 1))
                .thenReturn(new OmdbSearchResponse(List.of(item), "23", "True", null));

        MovieSearchResponse result = service.search("  inception ", 2010, 1);

        assertThat(result.totalResults()).isEqualTo(23);
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.results()).singleElement().satisfies(m -> {
            assertThat(m.id()).isEqualTo(ID);
            assertThat(m.year()).isEqualTo(2010);
            assertThat(m.posterUrl()).isEqualTo("https://img.test/p.jpg");
        });
        verify(repository).saveAll(anyIterable());
    }

    @Test
    void search_withoutResults_returnsEmptyPage() {
        when(omdbClient.searchMovies(any(), any(), any(Integer.class)))
                .thenReturn(new OmdbSearchResponse(null, "0", "False", "Movie not found!"));

        MovieSearchResponse result = service.search("zzzz", null, 1);

        assertThat(result.results()).isEmpty();
        assertThat(result.totalPages()).isZero();
        verify(repository, never()).saveAll(anyIterable());
    }

    @Test
    void search_stillAnswersWhenCacheFails() {
        var item = new OmdbSearchItem("tt0000001", "Film", "N/A", "N/A");
        when(omdbClient.searchMovies(any(), any(), any(Integer.class)))
                .thenReturn(new OmdbSearchResponse(List.of(item), "1", "True", null));
        when(repository.findAllById(anyIterable())).thenThrow(new DataIntegrityViolationException("dup"));

        MovieSearchResponse result = service.search("film", null, 1);

        assertThat(result.results()).singleElement().satisfies(m -> {
            assertThat(m.year()).isNull();
            assertThat(m.posterUrl()).isNull();
        });
    }

    @Test
    void getDetails_returnsFreshCacheWithoutCallingOmdb() {
        when(repository.findById(ID)).thenReturn(Optional.of(detailedMovie(NOW.minus(Duration.ofDays(1)))));

        MovieDetailsResponse result = service.getDetails(ID);

        assertThat(result.title()).isEqualTo("Cached");
        assertThat(result.genres()).containsExactly("Action", "Drama");
        verify(omdbClient, never()).getMovie(anyString());
    }

    @Test
    void getDetails_refreshesStaleCacheFromOmdb() {
        when(repository.findById(ID)).thenReturn(Optional.of(detailedMovie(NOW.minus(Duration.ofDays(30)))));
        when(omdbClient.getMovie(ID)).thenReturn(new OmdbMovieDetails(ID, "Inception", "2010", "PG-13",
                "16 Jul 2010", "148 min", "Action, Adventure, Sci-Fi", "Christopher Nolan",
                "Leonardo DiCaprio, Joseph Gordon-Levitt", "A thief...", "https://img.test/p.jpg", "8.8",
                "True", null));

        MovieDetailsResponse result = service.getDetails(ID);

        assertThat(result.title()).isEqualTo("Inception");
        assertThat(result.releaseDate()).isEqualTo(LocalDate.of(2010, 7, 16));
        assertThat(result.runtimeMinutes()).isEqualTo(148);
        assertThat(result.genres()).containsExactly("Action", "Adventure", "Sci-Fi");
        assertThat(result.actors()).containsExactly("Leonardo DiCaprio", "Joseph Gordon-Levitt");
        assertThat(result.imdbRating()).isEqualTo(8.8);
        verify(repository).save(any(Movie.class));
    }

    @Test
    void getDetails_normalizesNotAvailableValues() {
        when(repository.findById(ID)).thenReturn(Optional.empty());
        when(omdbClient.getMovie(ID)).thenReturn(new OmdbMovieDetails(ID, "Obscure", "N/A", "N/A", "N/A",
                "N/A", "N/A", "N/A", "N/A", "N/A", "N/A", "N/A", "True", null));

        MovieDetailsResponse result = service.getDetails(ID);

        assertThat(result.year()).isNull();
        assertThat(result.releaseDate()).isNull();
        assertThat(result.runtimeMinutes()).isNull();
        assertThat(result.genres()).isEmpty();
        assertThat(result.plot()).isNull();
        assertThat(result.imdbRating()).isNull();
    }

    @Test
    void getDetails_servesStaleCacheWhenOmdbIsDown() {
        when(repository.findById(ID)).thenReturn(Optional.of(detailedMovie(NOW.minus(Duration.ofDays(30)))));
        when(omdbClient.getMovie(ID)).thenThrow(new OmdbUnavailableException("down", false));

        assertThat(service.getDetails(ID).title()).isEqualTo("Cached");
    }

    @Test
    void getDetails_propagatesNotFoundWithoutCache() {
        when(repository.findById(ID)).thenReturn(Optional.empty());
        when(omdbClient.getMovie(ID)).thenThrow(new MovieNotFoundException(ID));

        assertThatThrownBy(() -> service.getDetails(ID)).isInstanceOf(MovieNotFoundException.class);
    }

    private static Movie detailedMovie(Instant fetchedAt) {
        Movie movie = new Movie(ID);
        movie.setTitle("Cached");
        movie.setGenres("Action,Drama");
        movie.setDetailsFetchedAt(fetchedAt);
        return movie;
    }
}
