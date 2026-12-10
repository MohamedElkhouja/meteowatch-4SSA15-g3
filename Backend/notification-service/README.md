# Notification Service

This FastAPI service stores notification templates and per-user notifications
in MongoDB, and registers with Eureka as `NOTIFICATION`.

## Configuration

| Environment variable | Default | Description |
|---|---|---|
| `PORT` | `8084` | HTTP port and registered Eureka instance port |
| `EUREKA_SERVER` | `http://localhost:8761/eureka` | Eureka server URL |
| `EUREKA_INSTANCE_HOST` | `127.0.0.1` | Address advertised to Eureka; set to a reachable host when running on another machine |
| `MONGODB_URI` | `mongodb://localhost:27017` | MongoDB connection URI |
| `MONGODB_DATABASE` | `notification_db` | MongoDB database name |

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

The service listens on `http://localhost:8084` by default. Once it starts,
`NOTIFICATION` should appear on the Eureka dashboard at `http://localhost:8761`.
Swagger UI is available at `http://localhost:8084/docs`, and the OpenAPI
document is available at `http://localhost:8084/openapi.json`.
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
