package tech.bassoum.moviefinder.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tech.bassoum.moviefinder.movie.MovieNotFoundException;
import tech.bassoum.moviefinder.tmdb.TmdbUnavailableException;

/**
 * Toutes les erreurs sortent au format ProblemDetail (RFC 9457).
 * Les erreurs MVC standard (validation, paramètre manquant...) sont gérées par la classe parente.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(MovieNotFoundException.class)
    ProblemDetail handleNotFound(MovieNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(TmdbUnavailableException.class)
    ProblemDetail handleTmdb(TmdbUnavailableException e) {
        HttpStatus status = e.isRateLimited() ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_GATEWAY;
        return ProblemDetail.forStatusAndDetail(status,
                "Le fournisseur de données films est momentanément indisponible, réessayez plus tard.");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception e) {
        log.error("Erreur inattendue", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne");
    }
}
