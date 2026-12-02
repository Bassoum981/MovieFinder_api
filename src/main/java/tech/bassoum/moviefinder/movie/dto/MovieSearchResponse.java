package tech.bassoum.moviefinder.movie.dto;

import java.util.List;

public record MovieSearchResponse(
        int page,
        int totalPages,
        long totalResults,
        List<MovieSummaryResponse> results
) {
}
