# user-service (Module 3 – Utilisateurs et abonnements)
**Responsable :** Chaima Amri · **Port :** 8083 · **Techno :** Spring Boot 3.3.5, Java 17, PostgreSQL

## Responsabilités (contexte borné : profil et préférences)
- Profil utilisateur lié au compte Keycloak (aucun mot de passe stocké ici)
- Villes favorites
- Abonnements aux alertes : région, niveau minimum et canal (email, push)

## Modèle de données
Base : **PostgreSQL** `subscription_db`, tables créées par Hibernate au démarrage.

| Entité | Champs | Unicité |
|---|---|---|
| `Utilisateur` | id, keycloakId, nom, email, telephone | keycloakId |
| `Abonnement` | id, utilisateurId, region, niveauMin, canal, actif | utilisateurId + region + canal |
| `VilleFavorite` | id, ville, utilisateurId | utilisateurId + ville |

- `niveauMin` : `VERT` < `JAUNE` < `ORANGE` < `ROUGE`. L'abonné est prévenu à partir de ce niveau.
- `canal` : `EMAIL` ou `PUSH`.

Diagramme de classes à jour : [classes.mmd](../../Documentation/Diagrams/user-service/classes.mmd).
Les fichiers SVG du même dossier viennent de la phase de conception : `classes.svg` montre un modèle
plus large (Region, Ville, Notification) que celui qui est codé.

## API REST

| Méthode | URI | Description | Codes |
|---|---|---|---|
| GET | /api/users/me | Mon profil, créé au premier appel depuis le jeton | 200, 401 |
| PUT | /api/users/me | Modifier mon profil | 200, 400, 401 |
| GET | /api/users/me/favorites | Mes villes favorites | 200, 401 |
| POST | /api/users/me/favorites | Ajouter une ville | 201, 400, 401, 409 |
| DELETE | /api/users/me/favorites/{ville} | Retirer une ville | 204, 401, 404 |
| GET | /api/users/me/subscriptions | Mes abonnements | 200, 401 |
| POST | /api/users/me/subscriptions | M'abonner | 201, 400, 401, 409 |
| PUT | /api/users/me/subscriptions/{id} | Modifier un abonnement | 200, 400, 401, 404, 409 |
| DELETE | /api/users/me/subscriptions/{id} | Supprimer un abonnement | 204, 401, 404 |
| GET | /api/users/subscribers?region=&niveau= | Abonnés actifs d'une région (appel interne) | 200, 400 |
| GET | /api/users | Tous les utilisateurs et leurs abonnements (admin) | 200, 401, 403 |

Exemple d'abonnement (`actif` vaut `true` s'il est absent) :

```json
{ "region": "Nord", "niveauMin": "ORANGE", "canal": "EMAIL" }
```

`subscribers` renvoie `keycloakId`, `email` et `canal`. Avec `niveau=ORANGE`, seuls les abonnements dont
`niveauMin` est `VERT`, `JAUNE` ou `ORANGE` sont gardés. Sans `niveau`, tous les abonnés actifs sont renvoyés.

## Sécurité
- Resource Server OAuth2 : le JWT de Keycloak (realm `MeteoWatch`) est vérifié par ce service, en plus de la gateway.
- Rôles lus dans `resource_access.gateway.roles`, comme dans api-gateway.
- L'identité vient toujours du claim `sub`. L'abonnement d'un autre utilisateur répond 404.
- Accès libre : `/actuator/health`, Swagger et `/api/users/subscribers`.
- `/api/users/subscribers` renvoie des emails sans demander de jeton : la gateway le bloque, et le port 8083
  ne doit pas être publié (il ne l'est pas dans Docker Compose).

## Lancement
Prérequis : Java 17, PostgreSQL avec une base `subscription_db`, Keycloak (8089) et Eureka (8761).

```
docker run -d --name subscription-db -e POSTGRES_DB=subscription_db -e POSTGRES_USER=meteo -e POSTGRES_PASSWORD=meteo -p 5432:5432 postgres:16-alpine
./mvnw spring-boot:run
```

Si le port 5432 est déjà pris (base de station-service), publier la base sur un autre port et définir `DB_PORT`.

| Variable | Défaut |
|---|---|
| `DB_HOST`, `DB_PORT` | `localhost`, `5432` |
| `DB_USER`, `DB_PASSWORD` | `meteo`, `meteo` |
| `EUREKA_URL` | `http://localhost:8761/eureka` |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8089/realms/MeteoWatch` |
| `CONFIG_SERVER_URL` | `http://localhost:8888` (facultatif) |

Swagger : http://localhost:8083/swagger-ui.html, ou http://localhost:8080/swagger-ui.html via la gateway (choisir Utilisateurs).

Avec Docker, depuis la racine du projet : `docker compose -f docker/docker-compose.yml up --build -d`.

## Tests

```
./mvnw test
```

Les tests appellent l'API complète avec H2 et des jetons simulés : ni PostgreSQL, ni Keycloak, ni Eureka.
Ils couvrent les accès, le profil, les favoris, les abonnements, l'isolation entre utilisateurs, le filtre des
abonnés et la liste admin. Essais manuels : `tests.http`.

## Interactions
| Direction | Service | Mode | Données |
|---|---|---|---|
| Destiné à | notification-service | REST (sync) | abonnés d'une région : keycloakId, email, canal |
| Dépend de | Keycloak | JWT | identité (sub, email, name) et rôles |
