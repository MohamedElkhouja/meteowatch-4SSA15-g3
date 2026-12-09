import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';

import { AlertApi } from '../../core/alert-api';
import { ALERTES_DEMO } from '../../core/demo-data';
import { Alerte, NIVEAU_LABEL, Niveau } from '../../core/models';
import { DemoBanner } from '../../shared/demo-banner';
import { Icon } from '../../shared/icon';

type Filtre = 'TOUTES' | Niveau;

/**
 * Page Alertes – branchée sur alert-service via l'API Gateway.
 * Si le service ne répond pas (Gateway arrêtée ou fallback du circuit breaker),
 * la page affiche les données de démonstration.
 */
@Component({
  selector: 'app-alertes',
  imports: [DatePipe, DemoBanner, Icon],
  templateUrl: './alertes.html',
  styleUrl: './alertes.scss'
})
export class Alertes {
  private readonly api = inject(AlertApi);

  protected readonly niveauLabel = NIVEAU_LABEL;
  protected readonly niveaux: Niveau[] = ['ROUGE', 'ORANGE', 'JAUNE', 'VERT'];

  protected readonly alertes = signal<Alerte[]>([]);
  protected readonly chargement = signal(true);
  protected readonly modeDemo = signal(false);
  protected readonly filtre = signal<Filtre>('TOUTES');
  protected readonly voirCloturees = signal(false);

  protected readonly ouvertes = computed(() => this.alertes().filter(a => a.statut === 'OUVERTE'));

  protected readonly visibles = computed(() =>
    this.alertes()
      .filter(a => this.voirCloturees() || a.statut === 'OUVERTE')
      .filter(a => this.filtre() === 'TOUTES' || a.niveau === this.filtre())
  );

  constructor() {
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.api.lister().subscribe({
      next: liste => {
        this.modeDemo.set(false);
        this.alertes.set(liste);
        this.chargement.set(false);
      },
      error: () => {
        this.modeDemo.set(true);
        this.alertes.set(structuredClone(ALERTES_DEMO));
        this.chargement.set(false);
      }
    });
  }

  protected compter(n: Niveau): number {
    return this.ouvertes().filter(a => a.niveau === n).length;
  }

  /** Clôture locale (démonstration) : alert-service n'expose pas encore de statut. */
  protected cloturer(a: Alerte): void {
    this.alertes.update(liste => liste.map(x => (x.id === a.id ? { ...x, statut: 'CLOTUREE' as const } : x)));
  }
}
