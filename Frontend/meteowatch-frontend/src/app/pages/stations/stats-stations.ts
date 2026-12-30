import { Component, inject, signal } from '@angular/core';
import { KeyValuePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';

interface Stats {
  totalStations: number;
  stationsActives: number;
  stationsDesactivees: number;
  capteursParType: Record<string, number>;
  capteursParEtat: Record<string, number>;
}

/** Statistiques calculees par analytics-service, via la Gateway. Masque si le service est arrete. */
@Component({
  selector: 'app-stats-stations',
  imports: [KeyValuePipe],
  template: `
    @if (stats(); as s) {
      <section style="margin: 0 0 1rem; padding: 1rem; border: 1px solid #8884; border-radius: 12px">
        <strong>Statistiques (analytics-service)</strong>
        <p>Stations : {{ s.totalStations }} · actives : {{ s.stationsActives }} · désactivées : {{ s.stationsDesactivees }}</p>
        <p>Capteurs par type :
          @for (c of s.capteursParType | keyvalue; track c.key) { <span>{{ c.key }} {{ c.value }} &nbsp; </span> }
        </p>
        <p>Capteurs par état :
          @for (c of s.capteursParEtat | keyvalue; track c.key) { <span>{{ c.key }} {{ c.value }} &nbsp; </span> }
        </p>
      </section>
    }
  `
})
export class StatsStations {
  protected readonly stats = signal<Stats | null>(null);

  constructor() {
    inject(HttpClient).get<Stats>('/api/analytics/stations').subscribe({
      next: (s) => this.stats.set(s),
      error: () => this.stats.set(null)
    });
  }
}
