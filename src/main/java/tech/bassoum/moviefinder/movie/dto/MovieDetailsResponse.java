package tech.bassoum.moviefinder.movie.dto;

import java.time.LocalDate;
import java.util.List;

public record MovieDetailsResponse(
        String id,
        String title,
        Integer year,
        LocalDate releaseDate,
        String rated,
        Integer runtimeMinutes,
        List<String> genres,
        String director,
        List<String> actors,
        String plot,
        String posterUrl,
        Double imdbRating
) {
}
