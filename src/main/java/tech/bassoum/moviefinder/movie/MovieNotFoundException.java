package tech.bassoum.moviefinder.movie;

public class MovieNotFoundException extends RuntimeException {

    public MovieNotFoundException(long id) {
        super("Film introuvable : " + id);
    }
}
