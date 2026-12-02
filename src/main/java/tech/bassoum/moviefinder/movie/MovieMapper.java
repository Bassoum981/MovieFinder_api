package tech.bassoum.moviefinder.movie;

import org.springframework.stereotype.Component;
import tech.bassoum.moviefinder.movie.dto.MovieDetailsResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSummaryResponse;
import tech.bassoum.moviefinder.omdb.dto.OmdbMovieDetails;
import tech.bassoum.moviefinder.omdb.dto.OmdbSearchItem;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conversions OMDb -> entité et entité -> réponses API.
 * OMDb renvoie tout en texte et "N/A" pour les valeurs absentes : tout est normalisé ici.
 */
@Component
public class MovieMapper {

    private static final DateTimeFormatter RELEASED_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final Pattern YEAR = Pattern.compile("^(\\d{4})");
    private static final Pattern RUNTIME = Pattern.compile("^(\\d+)\\s*min");

    /** Met à jour les champs "résumé" sans écraser les détails déjà connus. */
    public void applySummary(Movie movie, OmdbSearchItem src) {
        movie.setTitle(titleOrDefault(src.title()));
        movie.setYear(parseYear(src.year()));
        movie.setPosterUrl(clean(src.poster()));
    }

    public void applyDetails(Movie movie, OmdbMovieDetails src) {
        movie.setTitle(titleOrDefault(src.title()));
        movie.setYear(parseYear(src.year()));
        movie.setReleased(parseReleased(src.released()));
        movie.setRated(clean(src.rated()));
        movie.setRuntime(parseRuntime(src.runtime()));
        movie.setGenres(clean(src.genre()));
        movie.setDirector(clean(src.director()));
        movie.setActors(clean(src.actors()));
        movie.setPlot(clean(src.plot()));
        movie.setPosterUrl(clean(src.poster()));
        movie.setImdbRating(parseRating(src.imdbRating()));
    }

    public MovieSummaryResponse toSummary(OmdbSearchItem src) {
        return new MovieSummaryResponse(src.imdbId(), titleOrDefault(src.title()), parseYear(src.year()),
                clean(src.poster()));
    }

    public MovieDetailsResponse toDetails(Movie movie) {
        return new MovieDetailsResponse(
                movie.getId(),
                movie.getTitle(),
                movie.getYear(),
                movie.getReleased(),
                movie.getRated(),
                movie.getRuntime(),
                splitList(movie.getGenres()),
                movie.getDirector(),
                splitList(movie.getActors()),
                movie.getPlot(),
                movie.getPosterUrl(),
                movie.getImdbRating());
    }

    /** "N/A", chaîne vide ou null -> null. */
    static String clean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() || trimmed.equalsIgnoreCase("N/A") ? null : trimmed;
    }

    /** "2010" ou "2010–2015" -> 2010. */
    static Integer parseYear(String value) {
        return firstInt(YEAR, clean(value));
    }

    /** "148 min" -> 148. */
    static Integer parseRuntime(String value) {
        Integer minutes = firstInt(RUNTIME, clean(value));
        return minutes != null && minutes > 0 ? minutes : null;
    }

    /** "16 Jul 2010" -> 2010-07-16. */
    static LocalDate parseReleased(String value) {
        String cleaned = clean(value);
        if (cleaned == null) return null;
        try {
            return LocalDate.parse(cleaned, RELEASED_FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    static Double parseRating(String value) {
        String cleaned = clean(value);
        if (cleaned == null) return null;
        try {
            return Double.valueOf(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer firstInt(Pattern pattern, String value) {
        if (value == null) return null;
        Matcher m = pattern.matcher(value);
        return m.find() ? Integer.valueOf(m.group(1)) : null;
    }

    private static List<String> splitList(String csv) {
        return csv == null ? List.of()
                : Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private static String titleOrDefault(String title) {
        String cleaned = clean(title);
        return cleaned == null ? "Sans titre" : cleaned;
    }
}
