package tech.bassoum.moviefinder.omdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * OMDb répond HTTP 200 même en cas d'erreur : {@code Response = "False"} et {@code Error} renseigné.
 */
public record OmdbSearchResponse(
        @JsonProperty("Search") List<OmdbSearchItem> search,
        @JsonProperty("totalResults") String totalResults,
        @JsonProperty("Response") String response,
        @JsonProperty("Error") String error
) {
    public OmdbSearchResponse {
        search = search == null ? List.of() : List.copyOf(search);
    }

    public boolean isSuccess() {
        return "True".equalsIgnoreCase(response);
    }
}
