package tech.bassoum.moviefinder.movie;

import org.springframework.stereotype.Component;
import tech.bassoum.moviefinder.config.TmdbProperties;
import tech.bassoum.moviefinder.movie.dto.MovieDetailsResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSummaryResponse;
import tech.bassoum.moviefinder.tmdb.dto.TmdbMovieDetails;
import tech.bassoum.moviefinder.tmdb.dto.TmdbMovieSummary;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Conversions TMDB -> entité et entité -> réponses API.
 */
@Component
public class MovieMapper {

    private final String imageBaseUrl;

    public MovieMapper(TmdbProperties props) {
        this.imageBaseUrl = props.imageBaseUrl();
    }

    /** Met à jour les champs "résumé" sans écraser les détails déjà connus. */
    public void applySummary(Movie movie, TmdbMovieSummary src) {
        movie.setTitle(nonBlankOr(src.title(), src.originalTitle()));
        movie.setOriginalTitle(src.originalTitle());
        movie.setOverview(blankToNull(src.overview()));
        movie.setReleaseDate(parseDate(src.releaseDate()));
        movie.setPosterPath(blankToNull(src.posterPath()));
        movie.setVoteAverage(src.voteAverage());
    }

    public void applyDetails(Movie movie, TmdbMovieDetails src) {
        movie.setTitle(nonBlankOr(src.title(), src.originalTitle()));
        movie.setOriginalTitle(src.originalTitle());
        movie.setOverview(blankToNull(src.overview()));
        movie.setReleaseDate(parseDate(src.releaseDate()));
        movie.setPosterPath(blankToNull(src.posterPath()));
        movie.setVoteAverage(src.voteAverage());
        movie.setRuntime(src.runtime() != null && src.runtime() > 0 ? src.runtime() : null);
        movie.setGenres(src.genres().isEmpty() ? null : src.genres().stream()
                .map(TmdbMovieDetails.Genre::name)
                .collect(Collectors.joining(",")));
        movie.setImdbId(blankToNull(src.imdbId()));
    }

    public MovieSummaryResponse toSummary(TmdbMovieSummary src) {
        return new MovieSummaryResponse(
                src.id(),
                nonBlankOr(src.title(), src.originalTitle()),
                src.originalTitle(),
                parseDate(src.releaseDate()),
                blankToNull(src.overview()),
                posterUrl(src.posterPath()),
                src.voteAverage());
    }

    public MovieDetailsResponse toDetails(Movie movie) {
        List<String> genres = movie.getGenres() == null ? List.of()
                : Arrays.stream(movie.getGenres().split(",")).map(String::trim).filter(g -> !g.isEmpty()).toList();
        return new MovieDetailsResponse(
                movie.getId(),
                movie.getTitle(),
                movie.getOriginalTitle(),
                movie.getReleaseDate(),
                movie.getOverview(),
                posterUrl(movie.getPosterPath()),
                movie.getVoteAverage(),
                movie.getRuntime(),
                genres,
                movie.getImdbId());
    }

    private String posterUrl(String posterPath) {
        return isBlank(posterPath) ? null : imageBaseUrl + posterPath;
    }

    /** TMDB renvoie parfois "" ou une date partielle : on tolère en renvoyant null. */
    static LocalDate parseDate(String value) {
        if (isBlank(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String nonBlankOr(String value, String fallback) {
        if (!isBlank(value)) return value;
        return isBlank(fallback) ? "Sans titre" : fallback;
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
