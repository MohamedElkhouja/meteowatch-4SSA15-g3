# MeteoWatch – Frontend (Angular)

Front unique de la plateforme MeteoWatch, équipe **Tigers** (AWD 2026-2027, 4SSA15 G3).
Réalisé par **Maha Hammami**.

## Lancer le front

Prérequis : Node.js 20 ou plus, Angular CLI 21 (`npm install -g @angular/cli`).

```bash
cd Frontend/meteowatch-frontend
npm install        # la première fois seulement
npm start          # = ng serve, avec le proxy vers la Gateway
```

Ouvrir **http://localhost:4200**.

Pour tester Relevés avec les données réelles, démarrer MongoDB, RabbitMQ, Eureka (8761), readings-service (8084) et api-gateway (8085). Station-service (8081) est nécessaire pour valider une station ; sans lui, les relevés sont enregistrés avec le statut « à valider ».
Sans Gateway, les pages s'affichent quand même avec des données de démonstration.

## Comment le front appelle le back-end

Le front n'appelle **jamais** un microservice directement : tout passe par l'**API Gateway**.

```
Navigateur (4200) ──/api/...──► proxy Angular ──► API Gateway (8085) ──lb://──► microservices
```

Le fichier `proxy.conf.json` redirige `/api/releves` vers `http://127.0.0.1:8085` et les autres routes selon leur service.
Si la Gateway Relevés change de port, modifier uniquement le `target` de `/api/releves`.
Le proxy évite aussi les erreurs CORS en développement.

## Pages et état d'avancement

| Page | Route | Microservice | Responsable | État |
|---|---|---|---|---|
| Tableau de bord | `/tableau-de-bord` | analytics-service (8087) | Toute l'équipe | Démo (nombre de stations en direct) |
| Stations | `/stations` | station-service (8081) | Maha Hammami | **Branchée sur l'API** |
| Relevés | `/releves` | readings-service (8084) | Ramzi Ben Hmida | **Branchée sur l'API** |
| Prévisions | `/previsions` | forecast-service (8085) | Amine Arfaoui | **Branchée sur l'API** |
| Alertes | `/alertes` | alert-service (8082) | Linda Nebily | Démo |
| Notifications | `/notifications` | notification-service (8086) | Mohamed Taher Elkhouja | Démo |
| Utilisateurs | `/utilisateurs` | user-service (8083) | Chaima Amri | **Branchée sur l'API** |

## Structure

```
src/
├── index.html                 polices (Figtree, Space Grotesk), titre
├── styles.scss                couleurs, boutons, tableaux, badges (communs à toutes les pages)
└── app/
    ├── app.ts / app.html      menu latéral + en-tête (indicateur de connexion à la Gateway)
    ├── app.routes.ts          une route par microservice (chargement à la demande)
    ├── app.config.ts          HttpClient, routeur, langue française
    ├── core/
    │   ├── models.ts          interfaces TypeScript (contrats des API)
    │   ├── station-api.ts     appels HTTP de station-service  ← exemple à suivre
    │   └── demo-data.ts       données de démonstration des autres services
    ├── shared/                icônes, courbe SVG, bandeau « données de démonstration »
    └── pages/                 une page par microservice
```

## Brancher sa page sur son microservice (pour chaque membre)

1. Ajouter sa route dans la Gateway (`application.properties` de api-gateway), par exemple :
   ```properties
   spring.cloud.gateway.routes[2].id=ALERT-SERVICE
   spring.cloud.gateway.routes[2].uri=lb://alert-service
   spring.cloud.gateway.routes[2].predicates[0]=Path=/api/alertes/**
   ```
2. Créer `src/app/core/alert-api.ts` en copiant le modèle de `station-api.ts` :
   ```ts
   @Injectable({ providedIn: 'root' })
   export class AlertApi {
     private readonly http = inject(HttpClient);
     lister(): Observable<Alerte[]> {
       return this.http.get<Alerte[]>('/api/alertes');
     }
   }
   ```
3. Dans sa page, remplacer les données de démonstration par l'appel :
   ```ts
   private readonly api = inject(AlertApi);
   constructor() {
     this.api.lister().subscribe(liste => this.alertes.set(liste));
   }
   ```
4. Retirer `<app-demo-banner>` de sa page.

## Règles Git

- Travailler sur sa branche `feature/...`, jamais directement sur `main`.
- Ne jamais pousser `node_modules/`, `dist/` ou `.angular/` (déjà dans `.gitignore`).
- Fusion vers `develop` par Pull Request.
