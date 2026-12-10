# alert-service (Module 2 – Alertes et vigilances)
**Responsable :** Linda Nebily · **Port :** 8082 · **Techno :** Spring Boot

## Responsabilités (contexte borné : règles et cycle de vie des alertes)
- Définition des seuils (ex. température > 40 °C, vent > 80 km/h)
- Niveaux de vigilance : VERT, JAUNE, ORANGE, ROUGE
- Déclenchement, consultation et clôture des alertes ; historique

## Modèle de données
Base : **PostgreSQL** — historique d'alertes à interroger par statut, niveau et période.

| Entité | Attributs |
|---|---|
| Threshold | id, metric (TEMPERATURE, WIND, RAIN…), operator (>, <), value, level, region |
| Alert | id, stationId, region, thresholdId, level, measuredValue, status (OPEN, CLOSED), triggeredAt, closedAt |

## API REST

| Méthode | URI | Description | Codes |
|---|---|---|---|
| POST | /api/thresholds | Créer un seuil | 201, 400 |
| GET | /api/thresholds | Lister les seuils | 200 |
| PUT | /api/thresholds/{id} | Modifier | 200, 400, 404 |
| DELETE | /api/thresholds/{id} | Supprimer | 204, 404 |
| GET | /api/alerts | Alertes (filtres `?status=` `?level=` `?region=`) | 200 |
| GET | /api/alerts/{id} | Détail | 200, 404 |
| PUT | /api/alerts/{id}/close | Clôturer | 200, 404, 409 |
| GET | /api/alerts/history | Historique par période | 200 |

Événements : consomme `reading.recorded` · publie `alert.triggered`.

## Interactions
| Direction | Service | Mode | Données | Si indisponible |
|---|---|---|---|---|
| Consomme | readings-service | async (RabbitMQ) | nouveau relevé | messages conservés dans la file, traités au retour |
| Appelle | station-service | OpenFeign (sync) | région de la station | alerte créée sans région (fallback) |
| Publie | notification-service | async (RabbitMQ) | `alert.triggered` (id, titre, description, niveau, statut, date) | file persistante, aucune alerte perdue ; si RabbitMQ est arrêté, l'alerte reste enregistrée et l'erreur est journalisée |

Justification : le déclenchement est asynchrone pour ne pas ralentir l'enregistrement des relevés.

**Événement publié :** `AlertTriggered` sur l'exchange topic durable `meteowatch.events` (même déclaration que station-service),
clé de routage `alert.triggered`, à chaque création d'alerte (`POST /api/alertes`). Le message part **après le commit**
(`@TransactionalEventListener(AFTER_COMMIT)`) : aucune notification pour une alerte non enregistrée.
JSON (dates ISO-8601) :

```json
{"alerteId":12,"titre":"Orage 1","description":"Rafales a 100 km/h sur Tanger","niveau":"ORANGE","statut":"OUVERTE","dateCreation":"2026-12-10T13:26:35.6852587"}
```

Connexion : `RABBIT_HOST`, `RABBIT_USER`, `RABBIT_PASSWORD` (par défaut `localhost`, `guest`, `guest`), port 5672.
RabbitMQ en local : `cd Backend/station-service && docker compose -f docker-compose.dev.yml up -d rabbitmq` (dashboard http://localhost:15672, guest/guest).

## Tester avec le Frontend

Démarrer dans cet ordre (chaque commande dans son propre terminal, depuis la racine du dépôt) :

| # | Projet | Commande | Port |
|---|---|---|---|
| 1 | PostgreSQL | base `alertesdb` (utilisateur `postgres`) | 5432 |
| 2 | Eureka | `cd Backend/eureka && mvn spring-boot:run` | 8761 |
| 3 | alert-service | `cd Backend/alert-service && mvn spring-boot:run` | 8082 |
| 4 | API Gateway | `cd Backend/api-gateway && mvn spring-boot:run` | 8080 |
| 5 | Frontend | `cd Frontend/meteowatch-frontend && npm install && npm start` | 4200 |

Puis ouvrir http://localhost:4200/alertes : la page liste, crée, modifie et supprime les alertes
(le proxy Angular envoie `/api/alertes` vers la Gateway). Le tableau de bord affiche aussi les alertes en cours.

**API réellement exposée (v1) :** `GET/POST /api/alertes` (filtre `?statut=OUVERTE|CLOTUREE`), `GET/PUT/DELETE /api/alertes/{id}`, `PUT /api/alertes/{id}/cloture` (200, 404, 409 si déjà clôturée), `PUT /api/alertes/{id}/reouverture` (200, 404, 409 si déjà ouverte)
(champs : `titre`, `description`, `niveau` = VERT | JAUNE | ORANGE | ROUGE, `emailAdmin` ; en lecture seule : `statut` = OUVERTE | CLOTUREE, `dateCreation`, `dateCloture`).

**Vérifier le circuit breaker :** arrêter alert-service puis cliquer sur « Actualiser ».
La Gateway répond `503` avec `{"message":"Service Alertes temporairement indisponible","degraded":true}`
et la page affiche le bandeau « Fallback de la Gateway ». Au redémarrage du service, « Actualiser » recharge les vraies données.

Routes utiles de la Gateway : `/api/alertes/**` (circuit breaker), `/static/alertes/**` (route statique),
`/alertes-vigilance-service/**` (route dynamique Eureka), Swagger : http://localhost:8080/swagger-ui.html