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
 * Film mis en cache depuis TMDB. L'identifiant est l'id TMDB.
 * {@code detailsFetchedAt} est null tant que seul le résumé (issu d'une recherche) est connu.
 */
@Entity
@Table(name = "movie")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Movie {

    @Id
    private Long id;

    @Column(nullable = false)
    private String title;

    private String originalTitle;

    @Column(columnDefinition = "TEXT")
    private String overview;

    private LocalDate releaseDate;

    private String posterPath;

    private Double voteAverage;

    private Integer runtime;

    /** Genres séparés par des virgules. */
    @Column(length = 500)
    private String genres;

    @Column(length = 20)
    private String imdbId;

    private Instant detailsFetchedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Movie(Long id) {
        this.id = id;
    }
}
