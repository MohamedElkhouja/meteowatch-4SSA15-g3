import { Component, computed, signal } from '@angular/core';
import { DatePipe } from '@angular/common';

import { ALERTES_DEMO } from '../../core/demo-data';
import { Alerte, NIVEAU_LABEL, Niveau } from '../../core/models';
import { DemoBanner } from '../../shared/demo-banner';
import { Icon } from '../../shared/icon';

type Filtre = 'TOUTES' | Niveau;

/** Page Alertes – à brancher sur alert-service (PostgreSQL). */
@Component({
  selector: 'app-alertes',
  imports: [DatePipe, DemoBanner, Icon],
  templateUrl: './alertes.html',
  styleUrl: './alertes.scss'
})
export class Alertes {
  protected readonly niveauLabel = NIVEAU_LABEL;
  protected readonly niveaux: Niveau[] = ['ROUGE', 'ORANGE', 'JAUNE', 'VERT'];

  protected readonly alertes = signal<Alerte[]>(structuredClone(ALERTES_DEMO));
  protected readonly filtre = signal<Filtre>('TOUTES');
  protected readonly voirCloturees = signal(false);

  protected readonly ouvertes = computed(() => this.alertes().filter(a => a.statut === 'OUVERTE'));

  protected readonly visibles = computed(() =>
    this.alertes()
      .filter(a => this.voirCloturees() || a.statut === 'OUVERTE')
      .filter(a => this.filtre() === 'TOUTES' || a.niveau === this.filtre())
  );

  protected compter(n: Niveau): number {
    return this.ouvertes().filter(a => a.niveau === n).length;
  }

  protected cloturer(a: Alerte): void {
    this.alertes.update(liste => liste.map(x => (x.id === a.id ? { ...x, statut: 'CLOTUREE' as const } : x)));
  }
}
