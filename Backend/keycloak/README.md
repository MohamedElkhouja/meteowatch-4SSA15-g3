# Keycloak – sécurité de MeteoWatch

L'API Gateway (port 8080) est protégée par Keycloak : toute requête `/api/**` doit porter un token JWT valide.
Le front Angular ouvre la page de connexion Keycloak au démarrage, puis envoie le token à chaque appel.

| Élément | Valeur |
|---|---|
| Keycloak | http://localhost:8089 (admin / admin) |
| Realm | `MeteoWatch` |
| Client de la gateway | `gateway` (confidentiel, rôles `admin`, `meteorologue` et `user`) |
| Client du front | `meteowatch-front` (public, http://localhost:4200) |
| Utilisateurs de test | `maha` / `maha123` (admin) – `ali` / `ali123` (user) – `meteorologue` / `meteorologue123` (meteorologue) |
| Rôles de realm | `ADMIN` (maha), `METEOROLOGUE` (meteorologue), `USER` (ali), en plus du rôle client |

## Installation (une seule fois par PC)

1. Télécharger Keycloak 26 (ZIP, *Distribution powered by Quarkus*) sur https://www.keycloak.org/downloads
   et le décompresser, par exemple dans `C:\Users\<vous>\keycloak-26.8.3`.
2. Lancer Keycloak sur le port **8089** (le port 8080 est celui de la gateway), dans un PowerShell :
   ```powershell
   $env:KC_BOOTSTRAP_ADMIN_USERNAME="admin"; $env:KC_BOOTSTRAP_ADMIN_PASSWORD="admin"
   cd "$HOME\keycloak-26.8.3\bin"
   .\kc.bat start-dev --http-port=8089
   ```
   Attendre `Listening on: http://localhost:8089`. Laisser la fenêtre ouverte et ne pas cliquer dedans
   (le mode « Sélection » de Windows met Keycloak en pause).
3. Importer le realm : ouvrir http://localhost:8089, se connecter (admin / admin),
   **Manage realms → Create realm → Resource file → Browse**, choisir `Backend/keycloak/meteowatch-realm.json`, puis **Create**.

Le realm, les deux clients, les rôles et les utilisateurs `maha`, `ali` et `meteorologue` sont créés.

Si le realm existe déjà, l'import ne le met pas à jour : le supprimer puis le réimporter pour obtenir
les rôles et l'utilisateur ajoutés.

## Ordre de démarrage

Keycloak (8089) → Eureka (8761) → les microservices → api-gateway (8080) → front (`npm start`, 4200).

## Droits par rôle (SecurityConfig de la gateway)

| Requête | Qui |
|---|---|
| `GET /api/stations/**`, `GET /api/capteurs/**` | `user`, `admin` |
| autres méthodes sur `/api/stations/**`, `/api/capteurs/**` | `admin` |
| `GET /api/users` (liste complète) | `admin` |
| `/api/users/subscribers` | personne : appel interne de notification-service, sans passer par la gateway |
| tout le reste de `/api/**` | tout utilisateur connecté |
| `/eureka/**` | libre |

Sans token : **401**. Token valide mais rôle insuffisant : **403**.

## Test avec Postman

Le secret du client `gateway` est généré à l'import : le copier dans **Clients → gateway → Credentials**.
Authorization → OAuth 2.0, Grant type **Password Credentials**,
Access Token URL `http://localhost:8089/realms/MeteoWatch/protocol/openid-connect/token`,
Client ID `gateway`, Client Secret, Username / Password d'un utilisateur de test.
