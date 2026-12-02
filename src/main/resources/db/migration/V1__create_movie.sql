CREATE TABLE movie
(
    id                 BIGINT       NOT NULL,
    title              VARCHAR(255) NOT NULL,
    original_title     VARCHAR(255) NULL,
    overview           TEXT         NULL,
    release_date       DATE         NULL,
    poster_path        VARCHAR(255) NULL,
    vote_average       DOUBLE       NULL,
    runtime            INT          NULL,
    genres             VARCHAR(500) NULL,
    imdb_id            VARCHAR(20)  NULL,
    details_fetched_at DATETIME(6)  NULL,
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    CONSTRAINT pk_movie PRIMARY KEY (id),
    INDEX idx_movie_title (title)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
