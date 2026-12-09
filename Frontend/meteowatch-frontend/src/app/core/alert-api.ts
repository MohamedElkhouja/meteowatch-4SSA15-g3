import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

import { Alerte, Niveau } from './models';

/** Format renvoyé par alert-service (GET /api/alertes). */
export interface AlerteDto {
  id: number;
  titre: string | null;
  description: string | null;
  niveau: string | null;
  emailAdmin: string | null;
}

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
 * (proxy.conf.json) redirige /api/alertes vers la Gateway (port 8080),
 * qui applique le circuit breaker et renvoie une réponse dégradée si le service est arrêté.
 */
@Injectable({ providedIn: 'root' })
export class AlertApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/alertes';

  lister(): Observable<Alerte[]> {
    return this.http.get<AlerteDto[] | { degraded: true; message: string }>(this.base).pipe(
      map(reponse => {
        // Réponse du fallback de la Gateway : le service est indisponible.
        if (!Array.isArray(reponse)) {
          throw new Error(reponse?.message ?? 'alert-service indisponible');
        }
        return reponse.map(AlertApi.versAlerte);
      })
    );
  }

  static niveau(valeur: string | null): Niveau {
    return NIVEAUX[(valeur ?? '').trim().toUpperCase()] ?? 'JAUNE';
  }

  /** Convertit une alerte du back-end vers le modèle affiché par le front. */
  static versAlerte(dto: AlerteDto): Alerte {
    return {
      id: dto.id,
      region: '',
      niveau: AlertApi.niveau(dto.niveau),
      phenomene: dto.titre ?? 'Alerte',
      debut: '',
      fin: '',
      statut: 'OUVERTE',
      message: dto.description ?? ''
    };
  }
}
