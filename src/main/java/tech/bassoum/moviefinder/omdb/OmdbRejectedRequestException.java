package tech.bassoum.moviefinder.omdb;

/**
 * OMDb (ou son pare-feu) a refusé la requête à cause de son contenu (HTTP 403) :
 * erreur imputable au client, pas une panne du fournisseur.
 */
public class OmdbRejectedRequestException extends RuntimeException {

    public OmdbRejectedRequestException() {
        super("La requête a été refusée par le fournisseur de données, reformulez-la.");
    }
}
