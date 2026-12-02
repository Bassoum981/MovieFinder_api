package tech.bassoum.moviefinder.tmdb;

/**
 * TMDB injoignable, en erreur ou nous limite (rate limit).
 */
public class TmdbUnavailableException extends RuntimeException {

    private final boolean rateLimited;

    public TmdbUnavailableException(String message, boolean rateLimited, Throwable cause) {
        super(message, cause);
        this.rateLimited = rateLimited;
    }

    public boolean isRateLimited() {
        return rateLimited;
    }
}
