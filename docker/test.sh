#!/usr/bin/env bash
# Teste la partie stations via la Gateway : jeton, roles et route lb://.
# Usage : bash docker/test.sh   (les services doivent etre lances)
KC=${KC:-http://localhost:8089}
GW=${GW:-http://localhost:8080}

jeton() { sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p'; }
code() { curl -s -m 15 -o /dev/null -w '%{http_code}' "$@"; }

# Le secret du client gateway est recree a chaque import du realm : on le lit dans Keycloak
connexion() {
  local admin id secret
  admin=$(curl -s -m 15 -d client_id=admin-cli -d username=admin -d password=admin -d grant_type=password \
    "$KC/realms/master/protocol/openid-connect/token" | jeton)
  id=$(curl -s -m 15 -H "Authorization: Bearer $admin" "$KC/admin/realms/MeteoWatch/clients?clientId=gateway" \
    | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
  secret=$(curl -s -m 15 -H "Authorization: Bearer $admin" "$KC/admin/realms/MeteoWatch/clients/$id/client-secret" \
    | grep -o '"value":"[^"]*"' | cut -d'"' -f4)
  curl -s -m 15 -u "gateway:$secret" -d grant_type=password -d "username=$1" -d "password=${1}123" \
    "$KC/realms/MeteoWatch/protocol/openid-connect/token" | jeton
}

echo "Attente de Keycloak, Eureka et station-service (5 minutes maximum)..."
for essai in $(seq 1 60); do
  MAHA=$(connexion maha)
  [ -n "$MAHA" ] && [ "$(code -H "Authorization: Bearer $MAHA" "$GW/api/stations")" = 200 ] && break
  sleep 5
done

ALI=$(connexion ali)
MAHA=$(connexion maha)
erreurs=0
verifier() { # libelle, code attendu, arguments curl
  local libelle=$1 attendu=$2 obtenu
  shift 2
  obtenu=$(code "$@")
  if [ "$obtenu" = "$attendu" ]; then echo "OK     $libelle : $obtenu"
  else echo "ECHEC  $libelle : $obtenu (attendu $attendu)"; erreurs=$((erreurs + 1)); fi
}

verifier "sans jeton, GET /api/stations" 401 "$GW/api/stations"
verifier "ali,  GET /api/stations" 200 -H "Authorization: Bearer $ALI" "$GW/api/stations"
verifier "ali,  DELETE /api/stations/999999" 403 -X DELETE -H "Authorization: Bearer $ALI" "$GW/api/stations/999999"
verifier "maha, DELETE /api/stations/999999" 404 -X DELETE -H "Authorization: Bearer $MAHA" "$GW/api/stations/999999"
verifier "Swagger des stations" 200 "$GW/v3/api-docs/stations"

echo "$erreurs erreur(s)"
[ "$erreurs" -eq 0 ]
