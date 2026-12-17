import { HttpInterceptorFn } from '@angular/common/http';
import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { from, switchMap } from 'rxjs';

/**
 * Connexion Keycloak du front (cours, slide 9 : "Front pour le login + Gateway pour filtrer").
 * Realm MeteoWatch, client public "meteowatch-front".
 * Les roles sont ceux du client "gateway" (admin, user), lus par l'API Gateway.
 */
export const keycloak = new Keycloak({
  url: 'http://localhost:8089',
  realm: 'MeteoWatch',
  clientId: 'meteowatch-front'
});

/** Appele dans main.ts avant le demarrage d'Angular : redirige vers la page de login Keycloak. */
export function initialiserKeycloak(): Promise<boolean> {
  return keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
}

@Injectable({ providedIn: 'root' })
export class Auth {
  /** Nom affiche dans l'en-tete (prenom + nom, sinon identifiant). */
  get nom(): string {
    const p = keycloak.tokenParsed as Record<string, string> | undefined;
    const complet = [p?.['given_name'], p?.['family_name']].filter(Boolean).join(' ');
    return complet || p?.['preferred_username'] || '';
  }

  get initiales(): string {
    return this.nom.split(' ').map((m) => m.charAt(0)).join('').slice(0, 2).toUpperCase();
  }

  /** Role client "gateway" : admin ou user. */
  get estAdmin(): boolean {
    return keycloak.hasResourceRole('admin', 'gateway');
  }

  get libelleRole(): string {
    return this.estAdmin ? 'Administrateur' : keycloak.hasResourceRole('user', 'gateway') ? 'Utilisateur' : 'Sans rôle';
  }

  deconnecter(): void {
    keycloak.logout({ redirectUri: window.location.origin });
  }
}

/** Ajoute le token JWT a chaque appel /api (envoye a l'API Gateway). */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith('/api') || !keycloak.authenticated) {
    return next(req);
  }
  // Rafraichit le token s'il expire dans moins de 30 s.
  return from(keycloak.updateToken(30).catch(() => keycloak.login())).pipe(
    switchMap(() => next(req.clone({ setHeaders: { Authorization: `Bearer ${keycloak.token}` } })))
  );
};
