package tech.bassoum.moviefinder.omdb;

/**
 * OMDb injoignable, en erreur, mal configuré ou quota journalier atteint.
 * Volontairement sans cause chaînée : les messages d'origine contiennent l'URL, donc la clé API.
 */
public class OmdbUnavailableException extends RuntimeException {

    private final boolean rateLimited;

    public OmdbUnavailableException(String message, boolean rateLimited) {
        super(message);
        this.rateLimited = rateLimited;
    }

    public boolean isRateLimited() {
        return rateLimited;
    }
}
