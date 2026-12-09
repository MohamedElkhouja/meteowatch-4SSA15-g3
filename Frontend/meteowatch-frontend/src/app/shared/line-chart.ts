import { Component, DestroyRef, ElementRef, afterNextRender, computed, inject, input, signal } from '@angular/core';

export interface Serie {
  nom: string;
  valeurs: number[];
  /** Nom d'une variable CSS, par exemple '--sea'. */
  couleur: string;
  pointillee?: boolean;
}

/**
 * Courbe SVG légère (sans bibliothèque).
 * Les axes s'adaptent automatiquement aux valeurs reçues.
 */
@Component({
  selector: 'app-line-chart',
  template: `
    <figure class="chart">
      <svg [attr.viewBox]="'0 0 ' + W() + ' ' + H" [attr.height]="H" role="img" [attr.aria-label]="titre()">
        @for (g of grille(); track g.y) {
          <line class="grid" [attr.x1]="PAD_L" [attr.x2]="W() - PAD_R" [attr.y1]="g.y" [attr.y2]="g.y" />
          <text class="axis" [attr.x]="PAD_L - 8" [attr.y]="g.y + 4" text-anchor="end">{{ g.label }}</text>
        }
        @for (x of etiquettesX(); track x.i) {
          <text class="axis" [attr.x]="x.x" [attr.y]="H - 6" text-anchor="middle">{{ x.label }}</text>
        }
        @for (s of traces(); track s.nom) {
          <path class="line" [attr.d]="s.d" [style.stroke]="'var(' + s.couleur + ')'"
                [attr.stroke-dasharray]="s.pointillee ? '6 5' : null" />
          @for (p of s.points; track $index) {
            <circle [attr.cx]="p.x" [attr.cy]="p.y" r="3" [style.fill]="'var(' + s.couleur + ')'" />
          }
        }
      </svg>
      <figcaption class="legend">
        @for (s of series(); track s.nom) {
          <span><i [class.dashed]="s.pointillee" [style.background]="'var(' + s.couleur + ')'"></i>{{ s.nom }}</span>
        }
      </figcaption>
    </figure>
  `,
  styles: `
    :host { display: block; }
    .chart { margin: 0; }
    svg { width: 100%; display: block; overflow: visible; }
    .grid { stroke: var(--line); stroke-width: 1; }
    .axis { fill: var(--muted); font-size: 12px; font-family: var(--font-num); }
    .line { fill: none; stroke-width: 2.4; stroke-linejoin: round; stroke-linecap: round; vector-effect: non-scaling-stroke; }
    .legend { display: flex; gap: 18px; margin-top: 10px; font-size: 13px; color: var(--muted); }
    .legend span { display: inline-flex; align-items: center; gap: 8px; }
    .legend i { width: 18px; height: 3px; border-radius: 2px; display: inline-block; }
      `
})
export class LineChart {
  readonly series = input.required<Serie[]>();
  readonly labels = input<string[]>([]);
  readonly unite = input('');
  readonly titre = input('Graphique');

  /** Largeur réelle du conteneur : le texte des axes garde sa taille sur tous les écrans. */
  protected readonly W = signal(640);
  protected readonly H = 240;
  protected readonly PAD_L = 44;
  protected readonly PAD_R = 12;
  private readonly PAD_T = 12;
  private readonly PAD_B = 28;

  private readonly bornes = computed(() => {
    const toutes = this.series().flatMap(s => s.valeurs);
    const min = Math.floor(Math.min(...toutes) - 1);
    const max = Math.ceil(Math.max(...toutes) + 1);
    return { min, max: max === min ? min + 1 : max };
  });

  constructor() {
    const hote = inject(ElementRef<HTMLElement>).nativeElement as HTMLElement;
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const observer = new ResizeObserver(entrees => {
        const largeur = Math.round(entrees[0].contentRect.width);
        if (largeur > 0) {
          this.W.set(largeur);
        }
      });
      observer.observe(hote);
      destroyRef.onDestroy(() => observer.disconnect());
    });
  }

  private readonly n = computed(() => Math.max(...this.series().map(s => s.valeurs.length), 2));

  private x(i: number): number {
    return this.PAD_L + (i * (this.W() - this.PAD_L - this.PAD_R)) / (this.n() - 1);
  }

  private y(v: number): number {
    const { min, max } = this.bornes();
    return this.PAD_T + ((max - v) * (this.H - this.PAD_T - this.PAD_B)) / (max - min);
  }

  protected readonly grille = computed(() => {
    const { min, max } = this.bornes();
    const pas = (max - min) / 4;
    return [0, 1, 2, 3, 4].map(k => {
      const v = min + k * pas;
      return { y: this.y(v), label: `${Math.round(v)}${this.unite()}` };
    });
  });

  protected readonly etiquettesX = computed(() => {
    const labels = this.labels();
    const place = Math.floor((this.W() - this.PAD_L) / 48);
    const saut = Math.max(1, Math.ceil(labels.length / place));
    return labels
      .map((label, i) => ({ i, label, x: this.x(i) }))
      .filter(e => e.i % saut === 0);
  });

  protected readonly traces = computed(() =>
    this.series().map(s => {
      const points = s.valeurs.map((v, i) => ({ x: this.x(i), y: this.y(v) }));
      const d = points.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(' ');
      return { ...s, points, d };
    })
  );
}
