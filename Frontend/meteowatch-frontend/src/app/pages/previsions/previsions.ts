import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';

import { ForecastApi } from '../../core/forecast-api';
import { VILLES_PREVISION, comparaisonDemo, previsionsDemo } from '../../core/demo-data';
import { Ciel, Forecast, ForecastComparison, PrevisionJour } from '../../core/models';
import { Icon, IconName } from '../../shared/icon';

@Component({
  selector: 'app-previsions',
  imports: [DatePipe, DecimalPipe, Icon],
  templateUrl: './previsions.html',
  styleUrl: './previsions.scss'
})
export class Previsions {
  private readonly api = inject(ForecastApi);
  private requeteId = 0;

  protected readonly villes = VILLES_PREVISION;
  protected readonly ville = signal(VILLES_PREVISION[0]);

  protected readonly jours = signal<PrevisionJour[]>([]);
  protected readonly comparaisons = signal<ForecastComparison[]>([]);
  protected readonly chargement = signal(true);
  protected readonly rafraichissement = signal(false);
  protected readonly modeDemo = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly erreurActualisation = signal<string | null>(null);
  protected readonly erreurComparaison = signal<string | null>(null);

  /** Échelle commune pour les barres min / max de la semaine. */
  protected readonly echelle = computed(() => {
    const j = this.jours();
    return { min: Math.min(...j.map(x => x.min)), max: Math.max(...j.map(x => x.max)) };
  });

  protected readonly fiabilite = computed(() => {
    const ecarts = this.comparaisons()
      .map(c => c.gap)
      .filter((gap): gap is number => gap !== null);
    return ecarts.length ? ecarts.reduce((sum, gap) => sum + Math.abs(gap), 0) / ecarts.length : null;
  });

  private readonly icones: Record<Ciel, IconName> = {
    sun: 'sun', cloud: 'cloud', cloudSun: 'cloudSun', rain: 'rain', storm: 'storm'
  };
  private readonly libelles: Record<Ciel, string> = {
    sun: 'Ensoleillé', cloud: 'Nuageux', cloudSun: 'Éclaircies', rain: 'Pluie', storm: 'Orages'
  };

  constructor() {
    this.charger();
  }

  protected icone(c: Ciel): IconName { return this.icones[c]; }
  protected libelle(c: Ciel): string { return this.libelles[c]; }

  protected position(v: number): number {
    const { min, max } = this.echelle();
    return ((v - min) / (max - min || 1)) * 100;
  }

  protected abs(v: number): number { return Math.abs(v); }

  protected selectionnerVille(ville: string): void {
    if (ville === this.ville()) {
      return;
    }
    this.ville.set(ville);
    this.charger();
  }

  protected actualiser(): void {
    const ville = this.ville();
    const requeteId = ++this.requeteId;
    this.rafraichissement.set(true);
    this.erreurActualisation.set(null);

    this.api.actualiser(ville).subscribe({
      next: forecasts => {
        if (requeteId !== this.requeteId) {
          return;
        }
        this.rafraichissement.set(false);
        this.appliquerPrevisions(ville, forecasts, requeteId);
      },
      error: err => {
        if (requeteId !== this.requeteId) {
          return;
        }
        this.rafraichissement.set(false);
        const enCache = ForecastApi.previsionsEnCache(err);
        if (enCache.length) {
          this.appliquerPrevisions(ville, enCache, requeteId);
          this.erreurActualisation.set('Open-Meteo est indisponible : les dernières prévisions enregistrées sont affichées.');
        } else {
          this.erreurActualisation.set(ForecastApi.message(err));
        }
      }
    });
  }

  protected reessayer(): void {
    this.charger();
  }

  private charger(): void {
    const ville = this.ville();
    const requeteId = ++this.requeteId;
    this.chargement.set(true);
    this.rafraichissement.set(false);
    this.modeDemo.set(false);
    this.erreur.set(null);
    this.erreurActualisation.set(null);
    this.erreurComparaison.set(null);
    this.comparaisons.set([]);

    this.api.charger(ville).subscribe({
      next: forecasts => {
        if (requeteId !== this.requeteId) {
          return;
        }
        this.chargement.set(false);
        this.appliquerPrevisions(ville, forecasts, requeteId);
      },
      error: err => {
        if (requeteId !== this.requeteId) {
          return;
        }
        this.chargement.set(false);
        const enCache = ForecastApi.previsionsEnCache(err);
        if (enCache.length) {
          this.appliquerPrevisions(ville, enCache, requeteId);
          this.erreurActualisation.set('Open-Meteo est indisponible : les dernières prévisions enregistrées sont affichées.');
        } else if (ForecastApi.estIndisponible(err)) {
          this.modeDemo.set(true);
          this.jours.set(previsionsDemo(ville));
          this.comparaisons.set(comparaisonDemo(ville).map(c => ({
            city: ville,
            date: c.date,
            forecastTempMin: null,
            forecastTempMax: c.prevu,
            observedTemp: c.reel,
            gap: c.reel - c.prevu,
            readingsAvailable: true
          })));
        } else {
          this.erreur.set(ForecastApi.message(err));
        }
      }
    });
  }

  private appliquerPrevisions(ville: string, forecasts: Forecast[], requeteId: number): void {
    if (!forecasts.length) {
      this.erreur.set('forecast-service n’a retourné aucune prévision.');
      return;
    }

    const tries = [...forecasts].sort((a, b) => a.forecastDate.localeCompare(b.forecastDate));
    this.erreur.set(null);
    this.erreurActualisation.set(null);
    this.erreurComparaison.set(null);
    this.comparaisons.set([]);
    this.modeDemo.set(false);
    this.jours.set(tries.map(forecast => this.versJour(forecast)));
    this.api.comparer(ville, tries[0].forecastDate).subscribe({
      next: comparison => {
        if (requeteId === this.requeteId) {
          this.comparaisons.set([comparison]);
        }
      },
      error: err => {
        if (requeteId === this.requeteId) {
          this.erreurComparaison.set(ForecastApi.message(err));
        }
      }
    });
  }

  private versJour(forecast: Forecast): PrevisionJour {
    return {
      date: forecast.forecastDate,
      ciel: this.ciel(forecast),
      min: forecast.tempMin,
      max: forecast.tempMax,
      precipitation: forecast.precipitation,
      vent: forecast.windSpeed
    };
  }

  private ciel(forecast: Forecast): Ciel {
    if (forecast.windSpeed >= 60 || forecast.precipitation >= 20) {
      return 'storm';
    }
    if (forecast.precipitation >= 5) {
      return 'rain';
    }
    if (forecast.precipitation > 0) {
      return 'cloud';
    }
    return 'sun';
  }
}
