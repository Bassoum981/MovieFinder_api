package tech.bassoum.moviefinder.omdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Détail OMDb. Les valeurs absentes valent "N/A" ; la normalisation est faite par le mapper.
 */
public record OmdbMovieDetails(
        @JsonProperty("imdbID") String imdbId,
        @JsonProperty("Title") String title,
        @JsonProperty("Year") String year,
        @JsonProperty("Rated") String rated,
        @JsonProperty("Released") String released,
        @JsonProperty("Runtime") String runtime,
        @JsonProperty("Genre") String genre,
        @JsonProperty("Director") String director,
        @JsonProperty("Actors") String actors,
        @JsonProperty("Plot") String plot,
        @JsonProperty("Poster") String poster,
        @JsonProperty("imdbRating") String imdbRating,
        @JsonProperty("Response") String response,
        @JsonProperty("Error") String error
) {
    public boolean isSuccess() {
        return "True".equalsIgnoreCase(response);
    }
}
