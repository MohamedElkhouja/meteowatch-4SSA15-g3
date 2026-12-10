# Notification Service

This FastAPI service stores notification templates and per-user notifications
in MongoDB, and registers with Eureka as `NOTIFICATION`.

## Configuration

| Environment variable | Default | Description |
|---|---|---|
| `PORT` | `8086` | HTTP port and registered Eureka instance port |
| `EUREKA_SERVER` | `http://localhost:8761/eureka` | Eureka server URL |
| `EUREKA_INSTANCE_HOST` | `127.0.0.1` | Address advertised to Eureka; set to a reachable host when running on another machine |
| `MONGODB_URI` | `mongodb://localhost:27017` | MongoDB connection URI |
| `MONGODB_DATABASE` | `notification_db` | MongoDB database name |
| `RABBIT_HOST` | `localhost` | RabbitMQ host (port `RABBIT_PORT`, default `5672`) |
| `RABBIT_USER` / `RABBIT_PASSWORD` | `guest` / `guest` | RabbitMQ credentials |

Notification endpoints require the `X-User-Id` header. This is a demo identity
mechanism, not authentication; use only behind a trusted gateway that sets the
header, and replace it with verified Keycloak identity before production.

## API

| Method | URI | Description | Codes |
|---|---|---|---|
| GET | `/api/notifications/me?read=false` | List my notifications; optional `read` filter | 200, 401 |
| PATCH | `/api/notifications/{notification_id}/read` | Mark my notification as read | 200, 401, 404 |
| GET | `/api/notifications/me/unread-count` | Count my unread notifications | 200, 401 |
| POST | `/api/templates` | Create a template (`name`, optional `subject`, `body`, `channel`) | 201, 400 |
| GET | `/api/templates` | List templates | 200 |
| PUT | `/api/templates/{template_id}` | Replace a template | 200, 400, 404 |
| DELETE | `/api/templates/{template_id}` | Delete a template | 204, 404 |

## Run on Windows

From this directory, create and activate a virtual environment, then install
the dependencies:

```powershell
py -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

Start the service:

```powershell
python main.py
```

The service listens on `http://localhost:8086` by default. Once it starts,
`NOTIFICATION` should appear on the Eureka dashboard at `http://localhost:8761`.
Swagger UI is available at `http://localhost:8086/docs`, and the OpenAPI
document is available at `http://localhost:8086/openapi.json`.
MongoDB must be running before the service starts. Template `channel` values
are `EMAIL` or `PUSH`.

To run another instance on a different port, open another terminal, activate
the same virtual environment, and run:

```powershell
$env:PORT = "8085"
python main.py
```

Override the Eureka URL with `EUREKA_SERVER` if the server is not running at
the default address. Set `EUREKA_INSTANCE_HOST` to a host reachable by the
gateway when running the service on another machine.

## Test

```powershell
python -m unittest discover -s tests
```
| GET | /api/notifications/me | Mes notifications (`?read=false`) | 200, 401 |
| PATCH | /api/notifications/{id}/read | Marquer comme lue | 200, 404 |
| GET | /api/notifications/me/unread-count | Nombre de non lues | 200 |
| POST | /api/templates | Créer un modèle | 201, 400 |
| GET | /api/templates | Lister | 200 |
| PUT | /api/templates/{id} | Modifier | 200, 404 |
| DELETE | /api/templates/{id} | Supprimer | 204, 404 |

Événement consommé : `alert.triggered`.

**Consumer RabbitMQ (`consumer.py`, lancé par `main.py` ou seul avec `python consumer.py`) :**

| File (durable) | Source | Format | Notification créée |
|---|---|---|---|
| `stationQueue` | station-service, exchange par défaut | texte | `title` = « Nouvelle station », `message` = texte reçu |
| `alertQueue` | exchange topic `meteowatch.events`, clé `alert.triggered` | JSON d'alert-service | `title` = « Alerte {niveau} : {titre} », `message` = description, `alertId` = alerteId |

Exemple de message `alert.triggered` :
`{"alerteId":12,"titre":"Orage 1","description":"Rafales a 100 km/h sur Tanger","niveau":"ORANGE","statut":"OUVERTE","dateCreation":"2026-12-10T13:26:35.6852587"}`

Acquittement manuel : `ack` après l'enregistrement MongoDB ; JSON invalide → `nack` sans remise en file (message abandonné, journalisé) ;
erreur MongoDB → `nack` avec remise en file après 5 s. Si le consumer est arrêté, les alertes attendent dans `alertQueue`.

## Interactions
| Direction | Service | Mode | Données | Si indisponible |
|---|---|---|---|---|
| Consomme | alert-service | async (RabbitMQ) | `alert.triggered` | message conservé dans la file |
| Appelle | user-service | OpenFeign (sync) | abonnés + canaux de la région | retry puis notification PENDING rejouée |
| Appelle | serveur SMTP / push | sync | envoi | statut FAILED, nouvelle tentative |
## Enregistrement dans Eureka

Instance 1 (port 8086) :
```
.\.venv\Scripts\python.exe main.py
```

Instance 2 (port 8094) :
```
$env:PORT=8094; .\.venv\Scripts\python.exe main.py
```

![Dashboard Eureka](../../Documentation/Diagrams/notification-service/eureka-dashboard.png)
# notification-service (Module 6 – Notifications)
**Responsable :** Mohamed Taher Elkhouja · **Port :** 8086 · **Techno :** FastAPI

## Responsabilités (contexte borné : diffusion des messages)
- Envoi des notifications suite aux alertes (email, push)
- Historique par utilisateur (lue / non lue)
- Modèles de messages

## Modèle de données
Base : **MySQL** — historique transactionnel (statut d'envoi, lu / non lu) et modèles structurés.

| Entité | Attributs |
|---|---|
| Notification | id, userId, alertId, channel (EMAIL, PUSH), subject, body, status (SENT, FAILED, PENDING), read, createdAt |
| MessageTemplate | id, code, channel, subject, body (avec variables {{region}}, {{level}}) |

## API REST

| Méthode | URI | Description | Codes |
|---|---|---|---|
| GET | /api/notifications/me | Mes notifications (`?read=false`) | 200, 401 |
| PATCH | /api/notifications/{id}/read | Marquer comme lue | 200, 404 |
| GET | /api/notifications/me/unread-count | Nombre de non lues | 200 |
| POST | /api/templates | Créer un modèle | 201, 400 |
| GET | /api/templates | Lister | 200 |
| PUT | /api/templates/{id} | Modifier | 200, 404 |
| DELETE | /api/templates/{id} | Supprimer | 204, 404 |

Événement consommé : `alert.triggered`.

## Interactions
| Direction | Service | Mode | Données | Si indisponible |
|---|---|---|---|---|
| Consomme | alert-service | async (RabbitMQ) | `alert.triggered` | message conservé dans la file |
| Appelle | user-service | OpenFeign (sync) | abonnés + canaux de la région | retry puis notification PENDING rejouée |
| Appelle | serveur SMTP / push | sync | envoi | statut FAILED, nouvelle tentative |
## Enregistrement dans Eureka

Instance 1 (port 8086) :
```
.\.venv\Scripts\python.exe main.py
```

Instance 2 (port 8094) :
```
$env:PORT=8094; .\.venv\Scripts\python.exe main.py
```

![Dashboard Eureka](../../Documentation/Diagrams/notification-service/eureka-dashboard.png)
