import { Component, computed, signal } from '@angular/core';

import { UTILISATEURS_DEMO } from '../../core/demo-data';
import { Role } from '../../core/models';
import { DemoBanner } from '../../shared/demo-banner';
import { Icon } from '../../shared/icon';

type Filtre = 'TOUS' | Role;

/** Page Utilisateurs et abonnements – à brancher sur user-service (PostgreSQL + Keycloak). */
@Component({
  selector: 'app-utilisateurs',
  imports: [DemoBanner, Icon],
  templateUrl: './utilisateurs.html',
  styleUrl: './utilisateurs.scss'
})
export class Utilisateurs {
  protected readonly roleLabel: Record<Role, string> = {
    ADMIN: 'Administrateur',
    METEOROLOGUE: 'Météorologue',
    USER: 'Citoyen'
  };
  protected readonly roles: Role[] = ['ADMIN', 'METEOROLOGUE', 'USER'];

  protected readonly utilisateurs = UTILISATEURS_DEMO;
  protected readonly filtre = signal<Filtre>('TOUS');
  protected readonly recherche = signal('');

  protected readonly visibles = computed(() => {
    const t = this.recherche().trim().toLowerCase();
    return this.utilisateurs
      .filter(u => this.filtre() === 'TOUS' || u.role === this.filtre())
      .filter(u => !t || u.nom.toLowerCase().includes(t) || u.email.toLowerCase().includes(t));
  });

  /** Nombre d'abonnés par région (pour cibler les notifications). */
  protected readonly parRegion = computed(() => {
    const compte = new Map<string, number>();
    for (const u of this.utilisateurs) {
      for (const r of u.regions) {
        compte.set(r, (compte.get(r) ?? 0) + 1);
      }
    }
    const liste = [...compte.entries()].map(([region, n]) => ({ region, n })).sort((a, b) => b.n - a.n);
    const max = Math.max(...liste.map(x => x.n));
    return liste.map(x => ({ ...x, pct: (x.n / max) * 100 }));
  });

  protected compter(r: Role): number {
    return this.utilisateurs.filter(u => u.role === r).length;
  }

  protected initiales(nom: string): string {
    return nom.split(' ').map(p => p[0]).slice(0, 2).join('').toUpperCase();
  }
}
