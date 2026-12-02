package tech.bassoum.moviefinder.movie;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ProblemDetail;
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
@Tag(name = "Films", description = "Recherche et détail de films (données OMDb, cache MySQL)")
@ApiResponse(responseCode = "401", description = "Header X-API-Key manquant ou invalide",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "502", description = "OMDb indisponible",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "503", description = "Quota journalier OMDb atteint",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @Operation(summary = "Rechercher des films par titre",
            description = "Seul le titre est obligatoire ; l'année sert uniquement à affiner. 10 résultats par page.")
    @ApiResponse(responseCode = "200", description = "Résultats (liste vide si aucun film ne correspond)")
    @ApiResponse(responseCode = "400", description = "Paramètres invalides ou recherche refusée par OMDb",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/search")
    public MovieSearchResponse search(
            @Parameter(description = "Titre ou partie du titre (obligatoire)", example = "inception")
            @RequestParam @NotBlank @Size(max = 100) String q,
            @Parameter(description = "Année de sortie (facultatif, laisser vide pour toutes les années)")
            @RequestParam(required = false) @Min(1874) @Max(2100) Integer year,
            @Parameter(description = "Numéro de page (facultatif, 1 par défaut)")
            @RequestParam(defaultValue = "1") @Min(1) @Max(100) int page) {
        return movieService.search(q, year, page);
    }

    @Operation(summary = "Détail d'un film", description = "Servi depuis le cache MySQL s'il est encore frais.")
    @ApiResponse(responseCode = "200", description = "Détail du film")
    @ApiResponse(responseCode = "400", description = "Identifiant IMDb invalide",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Film introuvable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public MovieDetailsResponse details(
            @Parameter(description = "Identifiant IMDb", example = "tt1375666")
            @PathVariable @Pattern(regexp = "tt\\d{7,10}", message = "Identifiant IMDb invalide (ex. tt1375666)")
            String id) {
        return movieService.getDetails(id);
    }
}
