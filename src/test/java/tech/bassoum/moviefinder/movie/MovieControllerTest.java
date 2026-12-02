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
import tech.bassoum.moviefinder.tmdb.TmdbUnavailableException;

import java.util.List;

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
                List.of(new MovieSummaryResponse(27205, "Inception", "Inception", null, null, null, 8.4))));

        mvc.perform(get("/api/movies/search").param("q", "inception").header("X-API-Key", "key-b"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].id").value(27205));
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
        mvc.perform(get("/api/movies/search").param("q", " ").param("page", "0").header("X-API-Key", "key-a"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void details_notFound_returns404() throws Exception {
        when(movieService.getDetails(99)).thenThrow(new MovieNotFoundException(99));

        mvc.perform(get("/api/movies/99").header("X-API-Key", "key-a"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Film introuvable : 99"));
    }

    @Test
    void details_tmdbDown_returns502() throws Exception {
        when(movieService.getDetails(1)).thenThrow(new TmdbUnavailableException("down", false, null));

        mvc.perform(get("/api/movies/1").header("X-API-Key", "key-a"))
                .andExpect(status().isBadGateway());
    }
}
