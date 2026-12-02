package tech.bassoum.moviefinder.omdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OmdbSearchItem(
        @JsonProperty("imdbID") String imdbId,
        @JsonProperty("Title") String title,
        @JsonProperty("Year") String year,
        @JsonProperty("Poster") String poster
) {
}
