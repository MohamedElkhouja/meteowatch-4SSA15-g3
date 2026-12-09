import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { Icon, IconName } from './shared/icon';
import { AlertApi } from './core/alert-api';
import { EtatApi, StationApi } from './core/station-api';

/** État global affiché dans l'en-tête : 'partiel' quand une seule des Gateway répond. */
type EtatGlobal = EtatApi | 'partiel';

const LIBELLE_ETAT: Record<EtatApi, string> = { inconnu: 'vérification…', connecte: 'connectée', 'hors-ligne': 'hors ligne' };

interface LienMenu {
  chemin: string;
  libelle: string;
  icone: IconName;
  service: string;
  /** true quand la page est déjà branchée sur le vrai microservice */
  branche?: boolean;
}

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe, Icon],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  private readonly stationApi = inject(StationApi);
  private readonly alertApi = inject(AlertApi);

  protected readonly menuOuvert = signal(false);
  /**
   * Le front utilise deux Gateway (voir proxy.conf.json) :
   * /api/alertes -> 8080 (alert-service), le reste de /api -> 8085 (station-service).
   * Le badge tient compte des deux au lieu de la seule Gateway des stations.
   */
  protected readonly etatApi = computed<EtatGlobal>(() => {
    const etats = [this.stationApi.etat(), this.alertApi.etat()];
    const connectees = etats.filter(e => e === 'connecte').length;
    if (connectees === etats.length) {
      return 'connecte';
    }
    if (connectees > 0) {
      return 'partiel';
    }
    return etats.every(e => e === 'hors-ligne') ? 'hors-ligne' : 'inconnu';
  });

  /** Détail par Gateway, affiché au survol du badge. */
  protected readonly detailApi = computed(() =>
    `Alertes (Gateway 8080) : ${LIBELLE_ETAT[this.alertApi.etat()]} · ` +
    `Stations (Gateway 8085) : ${LIBELLE_ETAT[this.stationApi.etat()]}. Cliquer pour vérifier.`
  );
  protected readonly aujourdhui = new Date();

  protected readonly suivi: LienMenu[] = [
    { chemin: '/tableau-de-bord', libelle: 'Tableau de bord', icone: 'dashboard', service: 'analytics-service (service commun)' },
    { chemin: '/stations', libelle: 'Stations', icone: 'station', service: 'station-service', branche: true },
    { chemin: '/releves', libelle: 'Relevés', icone: 'thermometer', service: 'readings-service' },
    { chemin: '/previsions', libelle: 'Prévisions', icone: 'cloudSun', service: 'forecast-service' }
  ];

  protected readonly vigilance: LienMenu[] = [
    { chemin: '/alertes', libelle: 'Alertes', icone: 'alert', service: 'alert-service', branche: true },
    { chemin: '/notifications', libelle: 'Notifications', icone: 'bell', service: 'notification-service' },
    { chemin: '/utilisateurs', libelle: 'Utilisateurs', icone: 'users', service: 'user-service' }
  ];

  constructor() {
    // Premier appel pour savoir si les Gateway répondent (indicateur de l'en-tête).
    this.verifierConnexion();
  }

  protected verifierConnexion(): void {
    this.stationApi.lister().subscribe({ error: () => undefined });
    this.alertApi.lister().subscribe({ error: () => undefined });
  }
}
