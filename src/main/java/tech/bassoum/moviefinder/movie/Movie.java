package tech.bassoum.moviefinder.movie;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Film mis en cache depuis OMDb. L'identifiant est l'id IMDb (ex. tt1375666).
 * {@code detailsFetchedAt} est null tant que seul le résumé (issu d'une recherche) est connu.
 */
@Entity
@Table(name = "movie")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Movie {

    @Id
    @Column(length = 12)
    private String id;

    @Column(nullable = false)
    private String title;

    @Column(name = "release_year")
    private Integer year;

    private LocalDate released;

    @Column(length = 20)
    private String rated;

    private Integer runtime;

    /** Genres séparés par des virgules. */
    private String genres;

    @Column(length = 500)
    private String director;

    /** Acteurs principaux séparés par des virgules. */
    @Column(length = 500)
    private String actors;

    @Column(columnDefinition = "TEXT")
    private String plot;

    @Column(length = 500)
    private String posterUrl;

    private Double imdbRating;

    private Instant detailsFetchedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Movie(String id) {
        this.id = id;
    }
}
