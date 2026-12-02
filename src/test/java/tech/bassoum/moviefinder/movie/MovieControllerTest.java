package tech.bassoum.moviefinder.movie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tech.bassoum.moviefinder.config.SecurityConfig;
import tech.bassoum.moviefinder.movie.dto.MovieSearchResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSummaryResponse;
import tech.bassoum.moviefinder.omdb.OmdbRejectedRequestException;
import tech.bassoum.moviefinder.omdb.OmdbUnavailableException;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MovieController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "moviefinder.security.api-keys=key-a,key-b")
class MovieControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MovieService movieService;

    @Test
    void search_withValidKey_returns200() throws Exception {
        when(movieService.search("inception", null, 1)).thenReturn(new MovieSearchResponse(1, 1, 1,
                List.of(new MovieSummaryResponse("tt1375666", "Inception", 2010, null))));

        mvc.perform(get("/api/movies/search").param("q", "inception").header("X-API-Key", "key-b"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].id").value("tt1375666"))
                .andExpect(jsonPath("$.results[0].year").value(2010));
    }

    @Test
    void search_withoutKey_returns401() throws Exception {
        mvc.perform(get("/api/movies/search").param("q", "inception"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void search_withInvalidKey_returns401() throws Exception {
        mvc.perform(get("/api/movies/search").param("q", "inception").header("X-API-Key", "nope"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void search_withInvalidParams_returns400() throws Exception {
        mvc.perform(get("/api/movies/search").param("q", " ").param("page", "101").header("X-API-Key", "key-a"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void details_withInvalidImdbId_returns400() throws Exception {
        mvc.perform(get("/api/movies/27205").header("X-API-Key", "key-a"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(movieService);
    }

    @Test
    void details_notFound_returns404() throws Exception {
        when(movieService.getDetails("tt0000099")).thenThrow(new MovieNotFoundException("tt0000099"));

        mvc.perform(get("/api/movies/tt0000099").header("X-API-Key", "key-a"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Film introuvable : tt0000099"));
    }

    @Test
    void search_rejectedByOmdb_returns400() throws Exception {
        when(movieService.search("bad", null, 1)).thenThrow(new OmdbRejectedRequestException());

        mvc.perform(get("/api/movies/search").param("q", "bad").header("X-API-Key", "key-a"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void details_omdbDown_returns502() throws Exception {
        when(movieService.getDetails(anyString())).thenThrow(new OmdbUnavailableException("down", false));

        mvc.perform(get("/api/movies/tt0000001").header("X-API-Key", "key-a"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void details_omdbQuotaReached_returns503() throws Exception {
        when(movieService.getDetails(anyString())).thenThrow(new OmdbUnavailableException("quota", true));

        mvc.perform(get("/api/movies/tt0000001").header("X-API-Key", "key-a"))
                .andExpect(status().isServiceUnavailable());
    }
}
