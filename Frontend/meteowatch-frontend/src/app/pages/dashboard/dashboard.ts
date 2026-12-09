import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe, LowerCasePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

import { AlertApi } from '../../core/alert-api';
import { StationApi } from '../../core/station-api';
import { ALERTES_DEMO, HEURES_24, STATIONS_DEMO, TEMP_PREVUE_TUNIS, TEMP_RELEVEE_TUNIS, VIGILANCE_DEMO } from '../../core/demo-data';
import { Alerte, NIVEAU_LABEL, Niveau, Station } from '../../core/models';
import { DemoBanner } from '../../shared/demo-banner';
import { Icon, IconName } from '../../shared/icon';
import { LineChart, Serie } from '../../shared/line-chart';

@Component({
  selector: 'app-dashboard',
  imports: [DatePipe, DecimalPipe, LowerCasePipe, RouterLink, DemoBanner, Icon, LineChart],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss'
})
export class Dashboard {
  private readonly stationApi = inject(StationApi);
  private readonly alertApi = inject(AlertApi);

  protected readonly niveauLabel = NIVEAU_LABEL;
  protected readonly maintenant = new Date();
  protected readonly regions = VIGILANCE_DEMO;
  protected readonly heures = HEURES_24;

  /** Stations : vraies données si la Gateway répond, sinon démonstration. */
  private readonly stations = signal<Station[]>(STATIONS_DEMO);
  protected readonly stationsReelles = signal(false);

  /** Alertes : vraies données d'alert-service si la Gateway répond, sinon démonstration. */
  private readonly alertes = signal<Alerte[]>(ALERTES_DEMO);
  protected readonly alertesReelles = signal(false);
  protected readonly alertesOuvertes = computed(() => this.alertes().filter(a => a.statut === 'OUVERTE'));

  protected readonly chiffres = computed(() => {
    const actives = this.stations().filter(s => s.active).length;
    const capteursEnPanne = this.stations().flatMap(s => s.capteurs ?? []).filter(c => c.etat === 'EN_PANNE').length;
    return [
      { valeur: actives, libelle: 'stations actives', lien: '/stations', icone: 'station' as IconName, ton: 'sea' },
      { valeur: capteursEnPanne, libelle: 'capteurs en panne', lien: '/stations', icone: 'sensor' as IconName, ton: 'rouge' },
      { valeur: this.alertesOuvertes().length, libelle: 'alertes en cours', lien: '/alertes', icone: 'alert' as IconName, ton: 'orange' },
      { valeur: 1248, libelle: 'citoyens abonnés', lien: '/utilisateurs', icone: 'users' as IconName, ton: 'vert' }
    ];
  });

  /** Répartition des gouvernorats par niveau, pour la barre nationale. */
  protected readonly repartition = computed(() => {
    const niveaux: Niveau[] = ['ROUGE', 'ORANGE', 'JAUNE', 'VERT'];
    const total = this.regions.length;
    return niveaux
      .map(niveau => {
        const n = this.regions.filter(r => r.niveau === niveau).length;
        return { niveau, n, pct: (n / total) * 100 };
      })
      .filter(r => r.n > 0);
  });

  protected readonly niveauMax = computed<Niveau>(() => this.repartition()[0]?.niveau ?? 'VERT');

  protected readonly series: Serie[] = [
    { nom: 'Prévision (forecast-service)', valeurs: TEMP_PREVUE_TUNIS, couleur: '--sea', pointillee: true },
    { nom: 'Relevé réel (readings-service)', valeurs: TEMP_RELEVEE_TUNIS, couleur: '--vig-orange' }
  ];

  /** Valeurs affichées dans l'en-tête (Tunis-Carthage, dernier relevé). */
  protected readonly tempActuelle = TEMP_RELEVEE_TUNIS[TEMP_RELEVEE_TUNIS.length - 1];
  protected readonly tempMax = Math.max(...TEMP_RELEVEE_TUNIS);
  protected readonly tempMin = Math.min(...TEMP_RELEVEE_TUNIS);

  protected readonly ecartMoyen = (
    TEMP_RELEVEE_TUNIS.reduce((s, v, i) => s + Math.abs(v - TEMP_PREVUE_TUNIS[i]), 0) / TEMP_RELEVEE_TUNIS.length
  ).toFixed(1);

  constructor() {
    this.stationApi.lister().subscribe({
      next: liste => {
        this.stations.set(liste);
        this.stationsReelles.set(true);
      },
      error: () => this.stationsReelles.set(false)
    });
    this.alertApi.lister().subscribe({
      next: liste => {
        this.alertes.set(liste);
        this.alertesReelles.set(true);
      },
      error: () => this.alertesReelles.set(false)
    });
  }
}
