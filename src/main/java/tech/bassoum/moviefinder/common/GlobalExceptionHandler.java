package tech.bassoum.moviefinder.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tech.bassoum.moviefinder.movie.MovieNotFoundException;
import tech.bassoum.moviefinder.omdb.OmdbRejectedRequestException;
import tech.bassoum.moviefinder.omdb.OmdbUnavailableException;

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

    @ExceptionHandler(OmdbRejectedRequestException.class)
    ProblemDetail handleOmdbRejected(OmdbRejectedRequestException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(OmdbUnavailableException.class)
    ProblemDetail handleOmdb(OmdbUnavailableException e) {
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
