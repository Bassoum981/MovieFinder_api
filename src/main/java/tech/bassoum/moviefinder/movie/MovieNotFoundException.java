package tech.bassoum.moviefinder.movie;

public class MovieNotFoundException extends RuntimeException {

    public MovieNotFoundException(String id) {
        super("Film introuvable : " + id);
    }
}
