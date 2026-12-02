package tech.bassoum.moviefinder.movie.dto;

public record MovieSummaryResponse(
        String id,
        String title,
        Integer year,
        String posterUrl
) {
}
