package tech.bassoum.moviefinder.omdb;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tech.bassoum.moviefinder.config.OmdbProperties;
import tech.bassoum.moviefinder.movie.MovieNotFoundException;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OmdbClientTest {

    private MockRestServiceServer server;
    private OmdbClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://omdb.test");
        server = MockRestServiceServer.bindTo(builder).build();
        OmdbProperties props = new OmdbProperties("https://omdb.test", "secret-key",
                Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofDays(7));
        client = new OmdbClient(builder.build(), props);
    }

    @Test
    void search_sendsKeyAndParams() {
        server.expect(queryParam("apikey", "secret-key"))
                .andExpect(queryParam("s", "inception"))
                .andExpect(queryParam("type", "movie"))
                .andExpect(queryParam("y", "2010"))
                .andRespond(withSuccess("""
                        {"Search":[{"Title":"Inception","Year":"2010","imdbID":"tt1375666","Type":"movie","Poster":"N/A"}],
                         "totalResults":"1","Response":"True"}""", MediaType.APPLICATION_JSON));

        var result = client.searchMovies("inception", 2010, 1);

        assertThat(result.search()).singleElement().satisfies(i -> assertThat(i.imdbId()).isEqualTo("tt1375666"));
        server.verify();
    }

    @Test
    void search_movieNotFound_returnsEmpty() {
        server.expect(queryParam("s", "zzzz"))
                .andRespond(withSuccess("{\"Response\":\"False\",\"Error\":\"Movie not found!\"}", MediaType.APPLICATION_JSON));

        assertThat(client.searchMovies("zzzz", null, 1).search()).isEmpty();
    }

    @Test
    void details_incorrectId_throwsNotFound() {
        server.expect(queryParam("i", "tt0000000"))
                .andRespond(withSuccess("{\"Response\":\"False\",\"Error\":\"Incorrect IMDb ID.\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.getMovie("tt0000000")).isInstanceOf(MovieNotFoundException.class);
    }

    @Test
    void requestLimitReached_isRateLimited() {
        server.expect(queryParam("i", "tt1375666"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"Response\":\"False\",\"Error\":\"Request limit reached!\"}"));

        assertThatThrownBy(() -> client.getMovie("tt1375666"))
                .isInstanceOfSatisfying(OmdbUnavailableException.class, e -> assertThat(e.isRateLimited()).isTrue());
    }

    @Test
    void forbidden_isRejectedRequest() {
        server.expect(queryParam("type", "movie"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> client.searchMovies("'; DROP TABLE movie;--", null, 1))
                .isInstanceOf(OmdbRejectedRequestException.class);
    }

    @Test
    void invalidKey_isUnavailableAndNeverLeaksKey() {
        server.expect(queryParam("i", "tt1375666"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"Response\":\"False\",\"Error\":\"Invalid API key!\"}"));

        assertThatThrownBy(() -> client.getMovie("tt1375666"))
                .isInstanceOfSatisfying(OmdbUnavailableException.class, e -> {
                    assertThat(e.isRateLimited()).isFalse();
                    assertThat(e.getMessage()).doesNotContain("secret-key");
                    assertThat(e.getCause()).isNull();
                });
    }
}
