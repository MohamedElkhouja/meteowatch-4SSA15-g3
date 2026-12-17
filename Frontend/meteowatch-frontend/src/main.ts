import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { initialiserKeycloak } from './app/core/auth';

// Connexion Keycloak d'abord, puis demarrage de l'application.
initialiserKeycloak()
  .then(() => bootstrapApplication(App, appConfig))
  .catch((err) => console.error('Keycloak / demarrage :', err));
