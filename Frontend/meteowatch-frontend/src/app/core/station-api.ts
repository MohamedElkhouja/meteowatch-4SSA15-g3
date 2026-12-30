import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

import { Capteur, CapteurRequest, EtatCapteur, Station, StationRequest } from './models';

export type EtatApi = 'inconnu' | 'connecte' | 'hors-ligne';

/**
 * Client HTTP de station-service.
 * Toutes les requêtes passent par l'API Gateway : en développement, le proxy
 * Angular (proxy.conf.json) redirige /api/stations et /api/capteurs vers
 * l'API Gateway (http://localhost:8080), qui route vers lb://station-service.
 */
@Injectable({ providedIn: 'root' })
export class StationApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/stations';

  /** État de la connexion à la Gateway, affiché dans l'en-tête. */
  readonly etat = signal<EtatApi>('inconnu');

  lister(ville?: string): Observable<Station[]> {
    let params = new HttpParams();
    if (ville) {
      params = params.set('ville', ville);
    }
    return this.http.get<Station[]>(this.base, { params }).pipe(this.suivre());
  }

  trouver(id: number): Observable<Station> {
    return this.http.get<Station>(`${this.base}/${id}`).pipe(this.suivre());
  }

  creer(req: StationRequest): Observable<Station> {
    return this.http.post<Station>(this.base, req).pipe(this.suivre());
  }

  modifier(id: number, req: StationRequest): Observable<Station> {
    return this.http.put<Station>(`${this.base}/${id}`, req).pipe(this.suivre());
  }

  /** Suppression logique : la station passe à active = false (événement StationDeactivated). */
  desactiver(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`).pipe(this.suivre());
  }

  ajouterCapteur(stationId: number, req: CapteurRequest): Observable<Capteur> {
    return this.http.post<Capteur>(`${this.base}/${stationId}/capteurs`, req).pipe(this.suivre());
  }

  changerEtatCapteur(capteurId: number, etat: EtatCapteur): Observable<Capteur> {
    return this.http.patch<Capteur>(`/api/capteurs/${capteurId}/etat`, { etat }).pipe(this.suivre());
  }

  /** Met à jour l'indicateur de connexion selon la réponse. */
  private suivre<T>() {
    return tap<T>({
      next: () => this.etat.set('connecte'),
      error: (err: HttpErrorResponse) => {
        if (StationApi.estIndisponible(err)) {
          this.etat.set('hors-ligne');
        }
      }
    });
  }

  /**
   * Gateway arrêtée, service absent ou circuit breaker ouvert.
   * Une erreur 500 n'en fait pas partie : c'est une vraie erreur du service,
   * elle doit être affichée et ne pas faire basculer la page en mode démo.
   */
  static estIndisponible(err: HttpErrorResponse): boolean {
    return err.status === 0 || err.status === 502 || err.status === 503 || err.status === 504;
  }

  /** Message lisible à partir d'une erreur du back-end. */
  static message(err: HttpErrorResponse): string {
    if (StationApi.estIndisponible(err)) {
      return 'La Gateway ne répond pas. Vérifiez que api-gateway et station-service sont démarrés.';
    }
    const corps = err.error;
    if (corps && typeof corps === 'object') {
      if (typeof corps.message === 'string') {
        return corps.message;
      }
      if (corps.errors && typeof corps.errors === 'object') {
        return Object.values(corps.errors).join(' ');
      }
    }
    if (err.status === 401) {
      return 'Session expirée : reconnectez-vous.';
    }
    if (err.status === 403) {
      return 'Action réservée à l\'administrateur.';
    }
    if (err.status === 404) {
      return 'Élément introuvable.';
    }
    if (err.status === 400) {
      return 'Données invalides : vérifiez les champs du formulaire.';
    }
    return `Erreur ${err.status}.`;
  }
}
