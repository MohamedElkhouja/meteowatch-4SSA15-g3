#!/usr/bin/env bash
# Teste user-service via la Gateway avec les jetons de maha, ali et meteorologue.
# Usage : bash docker/test-users.sh   (les services doivent etre lances)
# Relancable : la region et la ville de test sont propres a chaque execution, puis supprimees.
cd "$(dirname "$0")/.." || exit 1
KC=${KC:-http://localhost:8089}
GW=${GW:-http://localhost:8080}
U="$GW/api/users"
# Fonctions de connexion partagees avec test.sh
eval "$(sed -n '/^jeton()/p; /^code()/p; /^connexion()/,/^}/p' docker/test.sh)"

echo "Attente de Keycloak, Eureka et user-service (5 minutes maximum)..."
for essai in $(seq 1 60); do
  MAHA=$(connexion maha)
  [ -n "$MAHA" ] && [ "$(code -H "Authorization: Bearer $MAHA" "$U/me")" = 200 ] && break
  sleep 5
done
ALI=$(connexion ali)
METEO=$(connexion meteorologue)

R="Test-$(date +%s)"
erreurs=0
CORPS=""
verifier() { # libelle, code attendu, jeton (ou -), arguments curl
  local libelle=$1 attendu=$2 token=$3 reponse obtenu
  shift 3
  local entete=()
  [ "$token" != - ] && entete=(-H "Authorization: Bearer $token")
  reponse=$(curl -s -m 15 -w '\n%{http_code}' "${entete[@]}" -H "Content-Type: application/json" "$@")
  obtenu=${reponse##*$'\n'}
  CORPS=${reponse%$'\n'*}
  if [ "$obtenu" = "$attendu" ]; then echo "OK     $obtenu  $libelle"
  else echo "ECHEC  $obtenu (attendu $attendu)  $libelle : $CORPS"; erreurs=$((erreurs + 1)); fi
}
contient() { # libelle, texte attendu dans la derniere reponse
  if [[ "$CORPS" == *"$2"* ]]; then echo "OK          $1"
  else echo "ECHEC       $1 : $CORPS"; erreurs=$((erreurs + 1)); fi
}
absent() {
  if [[ "$CORPS" != *"$2"* ]]; then echo "OK          $1"
  else echo "ECHEC       $1 : $CORPS"; erreurs=$((erreurs + 1)); fi
}

echo "--- Profil"
verifier "sans jeton, GET /me" 401 - "$U/me"
verifier "jeton invalide, GET /me" 401 "abc.def.ghi" "$U/me"
verifier "maha, GET /me" 200 "$MAHA" "$U/me"
contient "profil lie au compte Keycloak" '"keycloakId"'
verifier "meteorologue, GET /me" 200 "$METEO" "$U/me"
verifier "ali, GET /me" 200 "$ALI" "$U/me"
verifier "ali, PUT /me" 200 "$ALI" -X PUT -d '{"nom":"Ali Test","email":"ali@meteowatch.tn","telephone":"+216 20 123 456"}' "$U/me"
verifier "ali, relecture du profil" 200 "$ALI" "$U/me"
contient "telephone enregistre" '+216 20 123 456'
verifier "ali, PUT /me email invalide" 400 "$ALI" -X PUT -d '{"nom":"","email":"faux"}' "$U/me"

echo "--- Villes favorites"
verifier "ali, ajouter une ville" 201 "$ALI" -d "{\"ville\":\"$R\"}" "$U/me/favorites"
verifier "ali, meme ville" 409 "$ALI" -d "{\"ville\":\"$R\"}" "$U/me/favorites"
verifier "ali, ville vide" 400 "$ALI" -d '{"ville":" "}' "$U/me/favorites"
verifier "ali, lister" 200 "$ALI" "$U/me/favorites"
contient "ville presente" "$R"
verifier "maha, lister" 200 "$MAHA" "$U/me/favorites"
absent "ville d'ali invisible pour maha" "$R"
verifier "maha, retirer la ville d'ali" 404 "$MAHA" -X DELETE "$U/me/favorites/$R"
verifier "ali, retirer la ville" 204 "$ALI" -X DELETE "$U/me/favorites/$R"
verifier "ali, retirer encore" 404 "$ALI" -X DELETE "$U/me/favorites/$R"

echo "--- Abonnements"
ABO="{\"region\":\"$R\",\"niveauMin\":\"ORANGE\",\"canal\":\"EMAIL\"}"
verifier "ali, creer" 201 "$ALI" -d "$ABO" "$U/me/subscriptions"
ID=$(echo "$CORPS" | sed -n 's/.*"id":\([0-9]*\).*/\1/p')
verifier "ali, doublon" 409 "$ALI" -d "$ABO" "$U/me/subscriptions"
verifier "ali, niveau inconnu" 400 "$ALI" -d "{\"region\":\"$R\",\"niveauMin\":\"VIOLET\",\"canal\":\"EMAIL\"}" "$U/me/subscriptions"
verifier "ali, canal inconnu" 400 "$ALI" -d "{\"region\":\"$R\",\"niveauMin\":\"VERT\",\"canal\":\"SMS\"}" "$U/me/subscriptions"
verifier "sans jeton, creer" 401 - -d "$ABO" "$U/me/subscriptions"
verifier "ali, lister" 200 "$ALI" "$U/me/subscriptions"
contient "abonnement present" "$R"
verifier "ali, modifier" 200 "$ALI" -X PUT -d "{\"region\":\"$R\",\"niveauMin\":\"JAUNE\",\"canal\":\"EMAIL\",\"actif\":true}" "$U/me/subscriptions/$ID"
contient "niveau modifie" '"niveauMin":"JAUNE"'
verifier "maha, modifier l'abonnement d'ali" 404 "$MAHA" -X PUT -d "$ABO" "$U/me/subscriptions/$ID"
verifier "maha, resilier l'abonnement d'ali" 404 "$MAHA" -X DELETE "$U/me/subscriptions/$ID"
verifier "meteorologue, creer" 201 "$METEO" -d "{\"region\":\"$R\",\"niveauMin\":\"ROUGE\",\"canal\":\"PUSH\"}" "$U/me/subscriptions"
IDM=$(echo "$CORPS" | sed -n 's/.*"id":\([0-9]*\).*/\1/p')

echo "--- Liste complete (admin)"
verifier "ali, GET /api/users" 403 "$ALI" "$U"
verifier "meteorologue, GET /api/users" 403 "$METEO" "$U"
verifier "maha, GET /api/users" 200 "$MAHA" "$U"
contient "abonnement d'ali visible pour l'admin" "$R"

echo "--- Abonnes d'une region"
verifier "via la gateway, sans jeton" 401 - "$U/subscribers?region=$R"
verifier "via la gateway, ali" 403 "$ALI" "$U/subscribers?region=$R"
verifier "via la gateway, maha (admin)" 403 "$MAHA" "$U/subscribers?region=$R"
if curl -s -m 5 -o /dev/null http://localhost:8083/actuator/health; then
  echo "ECHEC       le port 8083 est publie sur le PC"; erreurs=$((erreurs + 1))
else echo "OK          port 8083 non publie sur le PC"; fi
# Appel depuis le reseau Docker, comme notification-service
interne() {
  CORPS=$(docker compose -f docker/docker-compose.yml exec -T rabbitmq \
    wget -q -O - "http://user-service:8083/api/users/subscribers?region=$R$1" 2>&1)
}
interne ""
contient "en interne sans jeton : ali (EMAIL)" '"canal":"EMAIL"'
contient "en interne sans jeton : meteorologue (PUSH)" '"canal":"PUSH"'
interne "&niveau=ORANGE"
contient "niveau ORANGE : ali garde (minimum JAUNE)" '"canal":"EMAIL"'
absent "niveau ORANGE : meteorologue ecarte (minimum ROUGE)" '"canal":"PUSH"'

echo "--- Resiliation"
verifier "ali, resilier" 204 "$ALI" -X DELETE "$U/me/subscriptions/$ID"
verifier "ali, resilier encore" 404 "$ALI" -X DELETE "$U/me/subscriptions/$ID"
verifier "meteorologue, resilier" 204 "$METEO" -X DELETE "$U/me/subscriptions/$IDM"
interne ""
contient "plus aucun abonne en interne" "[]"

verifier "Swagger des utilisateurs" 200 - "$GW/v3/api-docs/users"

echo "$erreurs erreur(s)"
[ "$erreurs" -eq 0 ]
