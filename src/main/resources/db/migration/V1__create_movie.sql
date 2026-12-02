CREATE TABLE movie
(
    id                 VARCHAR(12)  NOT NULL COMMENT 'Identifiant IMDb (ex. tt1375666)',
    title              VARCHAR(255) NOT NULL,
    release_year       INT          NULL,
    released           DATE         NULL,
    rated              VARCHAR(20)  NULL,
    runtime            INT          NULL,
    genres             VARCHAR(255) NULL,
    director           VARCHAR(500) NULL,
    actors             VARCHAR(500) NULL,
    plot               TEXT         NULL,
    poster_url         VARCHAR(500) NULL,
    imdb_rating        DOUBLE       NULL,
    details_fetched_at DATETIME(6)  NULL,
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    CONSTRAINT pk_movie PRIMARY KEY (id),
    INDEX idx_movie_title (title)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
