package tech.bassoum.moviefinder.movie.dto;

import java.time.LocalDate;
import java.util.List;

public record MovieDetailsResponse(
        long id,
        String title,
        String originalTitle,
        LocalDate releaseDate,
        String overview,
        String posterUrl,
        Double voteAverage,
        Integer runtimeMinutes,
        List<String> genres,
        String imdbId
) {
}
