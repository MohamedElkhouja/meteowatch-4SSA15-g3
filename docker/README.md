# Docker : parties stations et utilisateurs

Services : PostgreSQL (une base par service), RabbitMQ, Keycloak, Eureka, station-service,
user-service, API Gateway.
Chaque service Spring est construit avec `java.Dockerfile`.

```
docker compose -f docker/docker-compose.yml up --build -d
docker compose -f docker/docker-compose.yml ps
docker compose -f docker/docker-compose.yml down
```

Tests, une fois les services lances : `bash docker/test.sh` (stations) et `bash docker/test-users.sh` (utilisateurs).

Arretez d'abord les services lances dans IntelliJ (ports 8080, 8089 et 8761).

| Adresse | Role |
|---|---|
| http://localhost:8761 | Eureka |
| http://localhost:8080/swagger-ui.html | Swagger (choisir Stations ou Utilisateurs) |
| http://localhost:8089 | Keycloak (admin / admin) |
| http://localhost:15672 | RabbitMQ (guest / guest) |

Le secret du client `gateway` n'est pas dans l'export du realm : Keycloak en cree un
nouveau. Le copier dans Clients > gateway > Credentials.
