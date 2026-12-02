# MovieFinder API

API REST de recherche de films. Les données proviennent d'[OMDb](https://www.omdbapi.com) et sont mises en cache dans MySQL pour limiter les appels externes (quota OMDb gratuit : 1 000 requêtes/jour).

- Recherche de films par titre (année facultative), paginée
- Détail d'un film par identifiant IMDb (`tt1375666`)
- Cache MySQL des détails (7 jours par défaut), avec mode dégradé : si OMDb est indisponible, la dernière version connue est servie
- Authentification par clé API (`X-API-Key`)
- Erreurs au format [ProblemDetail (RFC 9457)](https://www.rfc-editor.org/rfc/rfc9457)
- Documentation Swagger / OpenAPI (activable)
- Image Docker optimisée pour les petits serveurs

## Stack

| | |
|---|---|
| Langage | Java 21 |
| Framework | Spring Boot 4 (Web MVC, Data JPA, Security, Validation, Actuator) |
| Base de données | MySQL 8, migrations Flyway |
| Client HTTP | Spring `RestClient` |
| Documentation | springdoc-openapi (Swagger UI) |
| Build | Gradle |
| Déploiement | Docker (multi-stage, JRE Alpine, utilisateur non-root) |

## Démarrage rapide

### Prérequis

- JDK 21
- Docker (pour MySQL), ou un serveur MySQL 8 existant
- Une clé OMDb gratuite : <https://www.omdbapi.com/apikey.aspx>

### 1. Configuration

```bash
cp .env.example .env
```

Renseigner au minimum dans `.env` :

```dotenv
DB_PASSWORD=...
DB_ROOT_PASSWORD=...
OMDB_API_KEY=...
MOVIEFINDER_API_KEYS=une-cle-client-forte
```

> `.env` est ignoré par Git. Ne jamais y commiter de secrets.

### 2. Base de données

```bash
docker compose up -d
```

Lance MySQL 8.4 sur `127.0.0.1:3306` avec une base `moviefinder`. Le schéma est créé automatiquement par Flyway au premier démarrage de l'API.

### 3. Lancer l'API

```bash
set -a && source .env && set +a
./gradlew bootRun
```

L'API écoute sur <http://localhost:8080>. Pour changer de port : `./gradlew bootRun --args='--server.port=8081'`.

### Profil `local` (optionnel)

Un fichier `src/main/resources/application-local.properties` (non versionné) peut surcharger la configuration pour le poste de développement, par exemple pour activer Swagger :

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/moviefinder
springdoc.api-docs.enabled=true
springdoc.swagger-ui.enabled=true
```

```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

## Utilisation de l'API

Toutes les routes `/api/**` exigent le header `X-API-Key` avec une des clés définies dans `MOVIEFINDER_API_KEYS`.

### Rechercher des films

```
GET /api/movies/search?q={titre}&year={année}&page={page}
```

| Paramètre | Obligatoire | Description |
|---|---|---|
| `q` | oui | Titre ou partie du titre (1 à 100 caractères) |
| `year` | non | Année de sortie (1874 à 2100) |
| `page` | non | Page de résultats, 10 films par page (1 à 100, défaut 1) |

```bash
curl -H "X-API-Key: $API_KEY" "http://localhost:8080/api/movies/search?q=inception"
```

```json
{
  "page": 1,
  "totalPages": 1,
  "totalResults": 6,
  "results": [
    {
      "id": "tt1375666",
      "title": "Inception",
      "year": 2010,
      "posterUrl": "https://m.media-amazon.com/images/..."
    }
  ]
}
```

Une recherche sans résultat renvoie `200` avec une liste vide.

### Détail d'un film

```
GET /api/movies/{id}
```

`id` est un identifiant IMDb (`tt` suivi de 7 à 10 chiffres).

```bash
curl -H "X-API-Key: $API_KEY" "http://localhost:8080/api/movies/tt1375666"
```

```json
{
  "id": "tt1375666",
  "title": "Inception",
  "year": 2010,
  "releaseDate": "2010-07-16",
  "rated": "PG-13",
  "runtimeMinutes": 148,
  "genres": ["Adventure", "Sci-Fi", "Thriller"],
  "director": "Christopher Nolan",
  "actors": ["Leonardo DiCaprio", "Joseph Gordon-Levitt", "Elliot Page"],
  "plot": "Dom Cobb is a skilled thief...",
  "posterUrl": "https://m.media-amazon.com/images/...",
  "imdbRating": 8.8
}
```

Les valeurs absentes chez OMDb (`"N/A"`) sont renvoyées à `null` (ou liste vide).

### Codes de réponse

| Code | Cas |
|---|---|
| `200` | Succès |
| `400` | Paramètre invalide, identifiant IMDb mal formé, ou recherche refusée par OMDb |
| `401` | Header `X-API-Key` absent ou invalide |
| `404` | Film introuvable |
| `502` | OMDb indisponible (et aucun cache disponible) |
| `503` | Quota journalier OMDb atteint |

Exemple d'erreur :

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Film introuvable : tt9999999999"
}
```

### Santé

```
GET /actuator/health
```

Public (sans clé), utilisé par le healthcheck Docker. Aucun autre endpoint Actuator n'est exposé.

### Swagger UI

Désactivé par défaut. Avec `SWAGGER_ENABLED=true` (ou le profil `local`) :

- Swagger UI : <http://localhost:8080/swagger-ui.html>
- Spécification OpenAPI : <http://localhost:8080/v3/api-docs>

Cliquer sur **Authorize** et saisir la clé API pour tester les routes.

## Configuration

Toute la configuration passe par des variables d'environnement (voir `.env.example`).

| Variable | Obligatoire | Défaut | Description |
|---|---|---|---|
| `DB_URL` | non | `jdbc:mysql://localhost:3306/moviefinder` | URL JDBC MySQL |
| `DB_USER` | non | `moviefinder` | Utilisateur MySQL |
| `DB_PASSWORD` | oui | | Mot de passe MySQL |
| `OMDB_API_KEY` | oui | | Clé OMDb (l'API refuse de démarrer sans) |
| `MOVIEFINDER_API_KEYS` | oui | | Clés clients autorisées, séparées par des virgules (l'API refuse de démarrer sans) |
| `OMDB_CACHE_TTL` | non | `7d` | Durée de validité du cache des détails |
| `OMDB_BASE_URL` | non | `https://www.omdbapi.com` | URL de l'API OMDb |
| `SWAGGER_ENABLED` | non | `false` | Active Swagger UI et `/v3/api-docs` |
| `DB_POOL_SIZE` | non | `5` | Taille max du pool de connexions MySQL |
| `SERVER_MAX_THREADS` | non | `50` | Nombre max de threads HTTP |
| `DB_ROOT_PASSWORD` | `docker compose` | | Mot de passe root du MySQL local (compose uniquement) |

## Tests

```bash
./gradlew test
```

- `MovieServiceTest` : logique métier (cache, fraîcheur, mode dégradé, normalisation des données OMDb)
- `MovieControllerTest` : sécurité, validation des paramètres, codes HTTP
- `OmdbClientTest` : client HTTP simulé (erreurs OMDb, quota, non-divulgation de la clé)

Les tests n'appellent ni OMDb ni MySQL.

## Docker

```bash
docker build -t moviefinder-api .

docker run -d -p 8080:8080 --memory=512m \
  -e DB_URL=jdbc:mysql://<hote-mysql>:3306/moviefinder \
  -e DB_USER -e DB_PASSWORD -e OMDB_API_KEY -e MOVIEFINDER_API_KEYS \
  moviefinder-api
```

L'image est réglée pour les serveurs modestes :

- JRE 21 Alpine, utilisateur non-root `app`
- JVM sobre (`SerialGC`, 70 % de la mémoire du conteneur) : environ 250 Mo au repos, moins de 300 Mo sous charge avec une limite de 512 Mo
- 5 connexions MySQL max, adapté à un serveur MySQL partagé entre plusieurs projets
- Healthcheck intégré sur `/actuator/health`

## Déploiement (Coolify)

1. Créer la base dans le serveur MySQL et donner les droits à l'utilisateur applicatif :
   ```sql
   CREATE DATABASE moviefinder CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   GRANT ALL PRIVILEGES ON moviefinder.* TO '<utilisateur>'@'%';
   ```
2. Créer une application depuis ce dépôt (branche `main`), build pack **Dockerfile**, port **8080**.
3. Définir les variables d'environnement (`DB_URL` avec le nom d'hôte interne du conteneur MySQL, `DB_USER`, `DB_PASSWORD`, `OMDB_API_KEY`, `MOVIEFINDER_API_KEYS`).
4. Healthcheck sur `/actuator/health`, limite mémoire recommandée : 512 Mo.
5. Déployer. Flyway crée le schéma au premier démarrage.

## Structure du projet

```
src/main/java/tech/bassoum/moviefinder/
├── MovieFinderApiApplication.java
├── common/      # Gestion globale des erreurs (ProblemDetail)
├── config/      # Sécurité, OpenAPI, configuration OMDb
├── movie/       # Contrôleur, service, entité, repository, mapper, DTO
├── omdb/        # Client HTTP OMDb et DTO
└── security/    # Filtre d'authentification par clé API
src/main/resources/
├── application.properties
└── db/migration/   # Migrations Flyway
```

## Sécurité

- Aucun secret dans le code : tout passe par les variables d'environnement.
- Les clés clients sont comparées en temps constant.
- La clé OMDb (transmise en paramètre d'URL, imposé par OMDb) n'apparaît jamais dans les logs ni dans les réponses.
- API sans état (pas de session, pas de cookie), CSRF désactivé.
- Swagger désactivé par défaut en production.
