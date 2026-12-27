# forecast-service (Module 5 – Prévisions)

**Responsable :** Amine Arfaoui · **Port :** 8085 · **Java :** 17 · **Spring Boot :** 3.3.5

Service de gestion des prévisions météo par ville. Il récupère les prévisions Open-Meteo, les met en cache dans MongoDB et permet de les consulter ou de les comparer aux relevés réels disponibles.

## Prérequis

- Java 17 et Maven
- MongoDB accessible (par défaut `mongodb://localhost:27017/forecast_db`)
- RabbitMQ accessible (par défaut `localhost:5672`) pour publier les événements de prévision
- Eureka sur `http://localhost:8761` pour résoudre `station-service` et `readings-service`
- `station-service` démarré pour récupérer les coordonnées d'une ville (ou des prévisions déjà en cache pour utiliser leurs coordonnées)
- Accès réseau à Open-Meteo pour actualiser les prévisions
- Config Server facultatif sur `http://localhost:8888`

Le nom enregistré auprès d'Eureka est `forecast-service`. Le service utilise une collection MongoDB `forecasts` et crée automatiquement un index unique sur `(city, forecastDate)`.

## Démarrer

Depuis le dossier `Backend/forecast-service` :

```bash
mvn clean install -DskipTests
mvn spring-boot:run
```

Variables de configuration facultatives :

| Variable | Valeur par défaut | Utilisation |
|---|---|---|
| `MONGODB_URI` | `mongodb://localhost:27017/forecast_db` | URI MongoDB |
| `RABBIT_HOST` | `localhost` | Hôte RabbitMQ |
| `RABBIT_PORT` | `5672` | Port RabbitMQ |
| `RABBIT_USER` | `guest` | Utilisateur RabbitMQ |
| `RABBIT_PASSWORD` | `guest` | Mot de passe RabbitMQ |
| `EUREKA_URL` | `http://localhost:8761/eureka` | URL Eureka |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | URL du Config Server facultatif |

Open-Meteo utilise `https://api.open-meteo.com` (propriété `openmeteo.url`).

## Modèle de données

Une prévision est stockée par ville et date. Lors d'un rafraîchissement, un document existant pour cette paire est mis à jour.

| Entité | Attributs |
|---|---|
| `Forecast` | `id`, `city`, `latitude`, `longitude`, `forecastDate`, `tempMin`, `tempMax`, `precipitation` (mm), `windSpeed` (km/h), `fetchedAt` |

## API REST

Base URL : `http://localhost:8085`

| Méthode | URI | Description | Codes |
|---|---|---|---|
| GET | `/api/forecasts?city={city}&days={1..7}` | Prévisions à partir d'aujourd'hui, par date. `days` vaut 7 par défaut. | 200, 400, 404 |
| POST | `/api/forecasts/refresh?city={city}` | Récupère et stocke synchroniquement 7 jours depuis Open-Meteo. | 201, 400, 404, 502 |
| GET | `/api/forecasts/compare?city={city}&date={YYYY-MM-DD}` | Compare les températures prévues et observées. | 200, 400, 404 |
| GET | `/api/forecasts/{id}` | Détail d'une prévision. | 200, 404 |

Les erreurs sont renvoyées au format RFC 7807 (`ProblemDetail`). En cas d'échec Open-Meteo, la réponse 502 inclut également `lastStoredForecasts`.

### Exemples

Actualiser les prévisions de Tunis :

```bash
curl -i -X POST "http://localhost:8085/api/forecasts/refresh?city=Tunis"
```

Lister les trois prochaines prévisions et consulter un document (remplacer `{id}` par l'identifiant reçu) :

```bash
curl "http://localhost:8085/api/forecasts?city=Tunis&days=3"
curl "http://localhost:8085/api/forecasts/{id}"
```

Comparer la prévision du jour :

```bash
curl "http://localhost:8085/api/forecasts/compare?city=Tunis&date=2026-12-03"
```

La comparaison renvoie `observedTemp: null`, `gap: null` et `readingsAvailable: false` quand aucun relevé n'est accessible.

## Interactions

| Service | Mode | Contrat utilisé | Si indisponible |
|---|---|---|---|
| Open-Meteo | HTTP synchrone (`RestClient`) | Prévisions quotidiennes sur 7 jours | 502 avec les prévisions déjà stockées |
| `station-service` | OpenFeign via Eureka | `GET /api/stations?ville={city}`; utilise `latitude`, `longitude`, `id`, `active` de la réponse | Utilise les dernières coordonnées en cache, sinon 404 |
| `readings-service` | OpenFeign via Eureka | `GET /api/releves?stationId=&from=&to=&page=&size=` (réponse paginée) | Comparaison sans relevés |
| RabbitMQ | Événement asynchrone | Publie `forecast.refreshed` sur l'exchange topic `meteowatch.events` après l'enregistrement des 7 prévisions | L'actualisation REST réussit, mais l'événement est journalisé comme non publié |

L'événement contient la ville, les données des sept jours (date, températures min/max, précipitations et vent) et l'heure de publication. Les consommateurs doivent lier une file à `meteowatch.events` avec la clé `forecast.refreshed`.

## Documentation et santé

- Swagger UI : [http://localhost:8085/swagger-ui.html](http://localhost:8085/swagger-ui.html)
- OpenAPI : [http://localhost:8085/v3/api-docs](http://localhost:8085/v3/api-docs)
- Santé Actuator : [http://localhost:8085/actuator/health](http://localhost:8085/actuator/health)
- Info Actuator : [http://localhost:8085/actuator/info](http://localhost:8085/actuator/info)
