import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Abonnement, AbonnementRequest, Profil, ProfilRequest, Utilisateur, VilleFavorite } from './models';
import { StationApi } from './station-api';

/**
 * Client HTTP de user-service.
 * Toutes les requêtes passent par l'API Gateway : en développement, le proxy
 * Angular (proxy.conf.json) redirige /api/users vers http://localhost:8080.
 * L'utilisateur est identifié par son jeton, jamais par un identifiant dans l'URL.
 */
@Injectable({ providedIn: 'root' })
export class UserApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/users';

  profil(): Observable<Profil> {
    return this.http.get<Profil>(`${this.base}/me`);
  }

  modifierProfil(req: ProfilRequest): Observable<Profil> {
    return this.http.put<Profil>(`${this.base}/me`, req);
  }

  favoris(): Observable<VilleFavorite[]> {
    return this.http.get<VilleFavorite[]>(`${this.base}/me/favorites`);
  }

  ajouterFavori(ville: string): Observable<VilleFavorite> {
    return this.http.post<VilleFavorite>(`${this.base}/me/favorites`, { ville });
  }

  retirerFavori(ville: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/me/favorites/${encodeURIComponent(ville)}`);
  }

  abonnements(): Observable<Abonnement[]> {
    return this.http.get<Abonnement[]>(`${this.base}/me/subscriptions`);
  }

  creerAbonnement(req: AbonnementRequest): Observable<Abonnement> {
    return this.http.post<Abonnement>(`${this.base}/me/subscriptions`, req);
  }

  modifierAbonnement(id: number, req: AbonnementRequest): Observable<Abonnement> {
    return this.http.put<Abonnement>(`${this.base}/me/subscriptions/${id}`, req);
  }

  supprimerAbonnement(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/me/subscriptions/${id}`);
  }

  /** Liste complète : réservée à l'administrateur (403 sinon). */
  lister(): Observable<Utilisateur[]> {
    return this.http.get<Utilisateur[]>(this.base);
  }

  /** Message lisible à partir d'une erreur du back-end. */
  static message(err: HttpErrorResponse): string {
    return StationApi.estIndisponible(err)
      ? 'La Gateway ne répond pas. Vérifiez que api-gateway et user-service sont démarrés.'
      : StationApi.message(err);
  }
}
