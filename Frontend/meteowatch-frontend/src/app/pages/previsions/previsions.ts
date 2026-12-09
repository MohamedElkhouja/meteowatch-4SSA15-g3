import { Component, computed, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';

import { VILLES_PREVISION, comparaisonDemo, previsionsDemo } from '../../core/demo-data';
import { Ciel } from '../../core/models';
import { DemoBanner } from '../../shared/demo-banner';
import { Icon, IconName } from '../../shared/icon';

/** Page Prévisions – à brancher sur forecast-service (MongoDB + API Open-Meteo). */
@Component({
  selector: 'app-previsions',
  imports: [DatePipe, DecimalPipe, DemoBanner, Icon],
  templateUrl: './previsions.html',
  styleUrl: './previsions.scss'
})
export class Previsions {
  protected readonly villes = VILLES_PREVISION;
  protected readonly ville = signal(VILLES_PREVISION[0]);

  protected readonly jours = computed(() => previsionsDemo(this.ville()));
  protected readonly aujourdhui = computed(() => this.jours()[0]);
  protected readonly comparaison = computed(() => comparaisonDemo(this.ville()));

  /** Échelle commune pour les barres min / max de la semaine. */
  protected readonly echelle = computed(() => {
    const j = this.jours();
    return { min: Math.min(...j.map(x => x.min)), max: Math.max(...j.map(x => x.max)) };
  });

  protected readonly fiabilite = computed(() => {
    const c = this.comparaison();
    const moy = c.reduce((s, x) => s + Math.abs(x.reel - x.prevu), 0) / c.length;
    return moy;
  });

  private readonly icones: Record<Ciel, IconName> = {
    sun: 'sun', cloud: 'cloud', cloudSun: 'cloudSun', rain: 'rain', storm: 'storm'
  };
  private readonly libelles: Record<Ciel, string> = {
    sun: 'Ensoleillé', cloud: 'Nuageux', cloudSun: 'Éclaircies', rain: 'Pluie', storm: 'Orages'
  };

  protected icone(c: Ciel): IconName { return this.icones[c]; }
  protected libelle(c: Ciel): string { return this.libelles[c]; }

  protected position(v: number): number {
    const { min, max } = this.echelle();
    return ((v - min) / (max - min || 1)) * 100;
  }

  protected abs(v: number): number { return Math.abs(v); }
}
