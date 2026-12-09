import { Component, computed, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';

import { relevesDemo } from '../../core/demo-data';
import { DemoBanner } from '../../shared/demo-banner';
import { Icon } from '../../shared/icon';
import { LineChart, Serie } from '../../shared/line-chart';

/** Page Relevés – à brancher sur readings-service (MongoDB). */
@Component({
  selector: 'app-releves',
  imports: [DatePipe, DecimalPipe, DemoBanner, Icon, LineChart],
  templateUrl: './releves.html',
  styleUrl: './releves.scss'
})
export class Releves {
  protected readonly stations = [
    { nom: 'Tunis-Carthage', base: 14 },
    { nom: 'Bizerte', base: 13 },
    { nom: 'Monastir-Skanès', base: 16 },
    { nom: 'Sfax-Thyna', base: 17 },
    { nom: 'Tozeur-Nefta', base: 15 }
  ];

  protected readonly station = signal(this.stations[0].nom);

  protected readonly releves = computed(() => {
    const s = this.stations.find(x => x.nom === this.station()) ?? this.stations[0];
    return relevesDemo(s.nom, s.base);
  });

  protected readonly resume = computed(() => {
    const r = this.releves();
    const t = r.map(x => x.temperature);
    const dernier = r[r.length - 1];
    return {
      min: Math.min(...t),
      max: Math.max(...t),
      dernier,
      pluie: r.reduce((s, x) => s + x.pluie, 0),
      ventMax: Math.max(...r.map(x => x.vent))
    };
  });

  protected readonly heures = computed(() =>
    this.releves().map(r => new Date(r.date).getHours().toString().padStart(2, '0') + 'h')
  );

  protected readonly series = computed<Serie[]>(() => [
    { nom: 'Température (°C)', valeurs: this.releves().map(r => r.temperature), couleur: '--vig-orange' }
  ]);
}
