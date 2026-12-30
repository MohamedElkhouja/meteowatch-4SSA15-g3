"""analytics-service : statistiques sur les stations MeteoWatch (FastAPI)."""
import json
import os
from collections import Counter
from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI, HTTPException
from fastapi.security import HTTPBearer
from py_eureka_client.eureka_client import EurekaClient

PORT = int(os.getenv("PORT", "8087"))
EUREKA_SERVER = os.getenv("EUREKA_SERVER", "http://localhost:8761/eureka")
EUREKA_INSTANCE_HOST = os.getenv("EUREKA_INSTANCE_HOST", "127.0.0.1")

# Le jeton est verifie par l'API Gateway ; il est declare ici pour Swagger
bearer = HTTPBearer(auto_error=False, description="Jeton Keycloak verifie par l'API Gateway")


@asynccontextmanager
async def lifespan(app: FastAPI):
    client = EurekaClient(eureka_server=EUREKA_SERVER, app_name="analytics-service",
                          instance_port=PORT, instance_host=EUREKA_INSTANCE_HOST)
    await client.start()
    app.state.eureka = client
    try:
        yield
    finally:
        await client.stop()


app = FastAPI(title="MeteoWatch - analytics-service", version="1.0",
              openapi_url="/v3/api-docs", servers=[{"url": "/", "description": "API Gateway"}],
              lifespan=lifespan)


@app.get("/api/analytics/stations", summary="Statistiques des stations et capteurs",
         dependencies=[Depends(bearer)],
         responses={401: {"description": "Jeton absent ou invalide"},
                    503: {"description": "station-service indisponible"}})
async def statistiques():
    # Appel synchrone a station-service, trouve par son nom dans Eureka
    try:
        reponse = await app.state.eureka.do_service("STATION-SERVICE", "/api/stations", timeout=5)
        stations = json.loads(reponse)
    except Exception:
        raise HTTPException(status_code=503, detail="station-service indisponible")

    actives = [s for s in stations if s["active"]]
    capteurs = [c for s in actives for c in s["capteurs"]]
    return {
        "totalStations": len(stations),
        "stationsActives": len(actives),
        "stationsDesactivees": len(stations) - len(actives),
        "stationsActivesParVille": Counter(s["ville"] for s in actives),
        "capteursParType": Counter(c["type"] for c in capteurs),
        "capteursParEtat": Counter(c["etat"] for c in capteurs),
    }
