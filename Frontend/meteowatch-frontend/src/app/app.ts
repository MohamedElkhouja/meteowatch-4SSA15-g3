import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { Icon, IconName } from './shared/icon';
import { StationApi } from './core/station-api';
import { Auth } from './core/auth';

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
  /** Utilisateur connecte via Keycloak (nom, role, deconnexion). */
  protected readonly auth = inject(Auth);

  protected readonly menuOuvert = signal(false);
  protected readonly etatApi = this.stationApi.etat;
  protected readonly aujourdhui = new Date();

  protected readonly suivi: LienMenu[] = [
    { chemin: '/tableau-de-bord', libelle: 'Tableau de bord', icone: 'dashboard', service: 'analytics-service (service commun)' },
    { chemin: '/stations', libelle: 'Stations', icone: 'station', service: 'station-service', branche: true },
    { chemin: '/releves', libelle: 'Relevés', icone: 'thermometer', service: 'readings-service' },
    { chemin: '/previsions', libelle: 'Prévisions', icone: 'cloudSun', service: 'forecast-service', branche: true }
  ];

  protected readonly vigilance: LienMenu[] = [
    { chemin: '/alertes', libelle: 'Alertes', icone: 'alert', service: 'alert-service' },
    { chemin: '/notifications', libelle: 'Notifications', icone: 'bell', service: 'notification-service' },
    { chemin: '/utilisateurs', libelle: 'Utilisateurs', icone: 'users', service: 'user-service' }
  ];

  constructor() {
    // Premier appel pour savoir si la Gateway répond (indicateur de l'en-tête).
    this.stationApi.lister().subscribe({ error: () => undefined });
  }

  protected verifierConnexion(): void {
    this.stationApi.lister().subscribe({ error: () => undefined });
  }
}
