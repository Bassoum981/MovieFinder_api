package tech.bassoum.moviefinder.movie.dto;

import java.time.LocalDate;

public record MovieSummaryResponse(
        long id,
        String title,
        String originalTitle,
        LocalDate releaseDate,
        String overview,
        String posterUrl,
        Double voteAverage
) {
}
