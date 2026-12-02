package tech.bassoum.moviefinder.movie;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tech.bassoum.moviefinder.movie.dto.MovieDetailsResponse;
import tech.bassoum.moviefinder.movie.dto.MovieSearchResponse;

/**
 * Les contraintes sur les paramètres sont validées nativement par Spring MVC
 * (HandlerMethodValidationException -> 400 ProblemDetail).
 */
@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @GetMapping("/search")
    public MovieSearchResponse search(
            @RequestParam @NotBlank @Size(max = 100) String q,
            @RequestParam(required = false) @Min(1874) @Max(2100) Integer year,
            @RequestParam(defaultValue = "1") @Min(1) @Max(100) int page) {
        return movieService.search(q, year, page);
    }

    /** @param id identifiant IMDb, ex. tt1375666 */
    @GetMapping("/{id}")
    public MovieDetailsResponse details(
            @PathVariable @Pattern(regexp = "tt\\d{7,10}", message = "Identifiant IMDb invalide (ex. tt1375666)")
            String id) {
        return movieService.getDetails(id);
    }
}
