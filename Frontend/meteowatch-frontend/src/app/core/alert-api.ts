import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

import { Alerte, Niveau } from './models';

/** Format échangé avec alert-service (/api/alertes). */
export interface AlerteDto {
  id: number;
  titre: string | null;
  description: string | null;
  niveau: string | null;
  emailAdmin: string | null;
  statut?: 'OUVERTE' | 'CLOTUREE' | null;
  dateCreation?: string | null;
  dateCloture?: string | null;
}

export type AlerteRequest = Pick<AlerteDto, 'titre' | 'description' | 'niveau' | 'emailAdmin'>;

/** Alerte affichée par le front, avec les données d'origine du back-end. */
export type AlerteVue = Alerte & { emailAdmin?: string | null; niveauBrut?: string | null };

/** Pourquoi le service n'a pas répondu. */
export type Panne = 'fallback' | 'gateway' | null;

/** Correspondance entre les niveaux saisis dans alert-service et les niveaux de vigilance. */
const NIVEAUX: Record<string, Niveau> = {
  VERT: 'VERT', FAIBLE: 'VERT', INFO: 'VERT', BAS: 'VERT',
  JAUNE: 'JAUNE', MOYEN: 'JAUNE', MODERE: 'JAUNE', MODÉRÉ: 'JAUNE',
  ORANGE: 'ORANGE', IMPORTANT: 'ORANGE', ELEVE: 'ORANGE', ÉLEVÉ: 'ORANGE', FORT: 'ORANGE',
  ROUGE: 'ROUGE', CRITIQUE: 'ROUGE', URGENT: 'ROUGE', EXTREME: 'ROUGE', EXTRÊME: 'ROUGE'
};

/**
 * Client HTTP d'alert-service (Linda Nebily).
 * Les requêtes passent par l'API Gateway : en développement, le proxy Angular
 * (proxy.conf.json) redirige /api/alertes vers la Gateway (port 8080).
 * Si alert-service est arrêté, le circuit breaker de la Gateway répond 503
 * avec { degraded: true, message } : c'est le fallback.
 */
@Injectable({ providedIn: 'root' })
export class AlertApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/alertes';

  lister(): Observable<AlerteVue[]> {
    return this.http.get<AlerteDto[]>(this.base).pipe(
      map(reponse => {
        if (!Array.isArray(reponse)) {
          throw new HttpErrorResponse({ status: 503, error: reponse });
        }
        return reponse.map(AlertApi.versAlerte).sort((a, b) => b.id - a.id);
      })
    );
  }

  creer(req: AlerteRequest): Observable<AlerteVue> {
    return this.http.post<AlerteDto>(this.base, req).pipe(map(AlertApi.versAlerte));
  }

  modifier(id: number, req: AlerteRequest): Observable<AlerteVue> {
    return this.http.put<AlerteDto>(`${this.base}/${id}`, req).pipe(map(AlertApi.versAlerte));
  }

  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }

  /** PUT /api/alertes/{id}/cloture : 200 si clôturée, 404 si introuvable, 409 si déjà clôturée. */
  cloturer(id: number): Observable<AlerteVue> {
    return this.http.put<AlerteDto>(`${this.base}/${id}/cloture`, null).pipe(map(AlertApi.versAlerte));
  }

  /** PUT /api/alertes/{id}/reouverture : 200 si rouverte, 404 si introuvable, 409 si déjà ouverte. */
  rouvrir(id: number): Observable<AlerteVue> {
    return this.http.put<AlerteDto>(`${this.base}/${id}/reouverture`, null).pipe(map(AlertApi.versAlerte));
  }

  static niveau(valeur: string | null | undefined): Niveau {
    return NIVEAUX[(valeur ?? '').trim().toUpperCase()] ?? 'JAUNE';
  }

  /** Convertit une alerte du back-end vers le modèle affiché par le front. */
  static versAlerte(dto: AlerteDto): AlerteVue {
    return {
      id: dto.id,
      region: '',
      niveau: AlertApi.niveau(dto.niveau),
      phenomene: dto.titre ?? 'Alerte',
      debut: dto.dateCreation ?? '',
      fin: dto.dateCloture ?? '',
      statut: dto.statut === 'CLOTUREE' ? 'CLOTUREE' : 'OUVERTE',
      message: dto.description ?? '',
      emailAdmin: dto.emailAdmin,
      niveauBrut: dto.niveau
    };
  }

  /** Fallback du circuit breaker (503 + degraded) ou Gateway injoignable. */
  static panne(err: HttpErrorResponse): Panne {
    if (err.error && typeof err.error === 'object' && err.error.degraded === true) {
      return 'fallback';
    }
    if ([0, 502, 503, 504].includes(err.status) || (err.status === 500 && typeof err.error !== 'object')) {
      return 'gateway';
    }
    return null;
  }

  /** Message lisible à partir d'une erreur. */
  static message(err: HttpErrorResponse): string {
    const panne = AlertApi.panne(err);
    if (panne === 'fallback') {
      return `${err.error.message ?? 'Service Alertes temporairement indisponible'}. Le circuit breaker a répondu à la place d'alert-service.`;
    }
    if (panne === 'gateway') {
      return "La Gateway ne répond pas. Vérifiez qu'eureka, api-gateway et alert-service sont démarrés.";
    }
    if (err.status === 404) {
      return 'Alerte introuvable : elle a peut-être déjà été supprimée.';
    }
    if (err.status === 409) {
      return err.error?.message ?? "Le statut de l'alerte a déjà changé.";
    }
    if (err.status === 400) {
      return 'Données invalides : vérifiez les champs du formulaire.';
    }
    return `Erreur ${err.status}.`;
  }
}
