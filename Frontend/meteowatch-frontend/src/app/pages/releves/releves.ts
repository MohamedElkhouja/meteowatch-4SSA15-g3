import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';

import { finalize } from 'rxjs';

import { Icon } from '../../shared/icon';
import { LineChart, Serie } from '../../shared/line-chart';

interface Releve {
  id: string;
  stationId: string;
  horodatage: string;
  temperature: number;
  humidite: number;
  pression: number;
  vitesseVent: number;
  precipitation: number;
  region: string | null;
  statut: string;
}

interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

interface ReleveRequest {
  stationId: string;
  horodatage: string;
  temperature: number;
  humidite: number;
  pression: number;
  vitesseVent: number;
  precipitation: number;
}

function dateLocaleInput(): string {
  const date = new Date();
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
  return date.toISOString().slice(0, 16);
}

@Component({
  selector: 'app-releves',
  imports: [DatePipe, DecimalPipe, Icon, LineChart],
  templateUrl: './releves.html',
  styleUrl: './releves.scss'
})
export class Releves implements OnInit {
  private readonly http = inject(HttpClient);

  protected readonly stationId = signal('1');
  protected readonly releves = signal<Releve[]>([]);
  protected readonly totalElements = signal(0);
  protected readonly loading = signal(false);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly horodatageInitial = dateLocaleInput();

  protected readonly resume = computed(() => {
    const readings = this.releves();
    const dernier = readings[readings.length - 1];
    if (!dernier) {
      return null;
    }

    const temperatures = readings.map(releve => releve.temperature);
    return {
      min: Math.min(...temperatures),
      max: Math.max(...temperatures),
      dernier,
      pluie: readings.reduce((total, releve) => total + releve.precipitation, 0),
      ventMax: Math.max(...readings.map(releve => releve.vitesseVent))
    };
  });

  protected readonly heures = computed(() =>
    this.releves().map(releve =>
      new Date(releve.horodatage).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })
    )
  );

  protected readonly series = computed<Serie[]>(() => [
    {
      nom: 'Température (°C)',
      valeurs: this.releves().map(releve => releve.temperature),
      couleur: '--vig-orange'
    }
  ]);

  ngOnInit(): void {
    this.charger();
  }

  protected onStationInput(event: Event): void {
    if (event.target instanceof HTMLInputElement) {
      this.stationId.set(event.target.value);
    }
  }

  protected charger(preserverSucces = false): void {
    const stationId = this.stationId().trim();
    if (!stationId) {
      this.error.set('Saisissez un identifiant de station pour charger ses relevés.');
      this.releves.set([]);
      this.totalElements.set(0);
      return;
    }

    const to = new Date();
    const from = new Date(to.getTime() - 24 * 60 * 60 * 1000);
    const params = new HttpParams()
      .set('stationId', stationId)
      .set('from', from.toISOString())
      .set('to', to.toISOString())
      .set('page', '0')
      .set('size', '100');

    this.loading.set(true);
    this.error.set(null);
    if (!preserverSucces) {
      this.success.set(null);
    }

    this.http.get<PageResponse<Releve>>('/api/releves', { params })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: response => {
          if (!Array.isArray(response.content)) {
            this.error.set('La réponse de readings-service ne contient pas de liste de relevés valide.');
            this.releves.set([]);
            this.totalElements.set(0);
            return;
          }

          const ordered = response.content.slice().sort(
            (a, b) => new Date(a.horodatage).getTime() - new Date(b.horodatage).getTime()
          );
          this.releves.set(ordered);
          this.totalElements.set(response.totalElements);
        },
        error: (cause: HttpErrorResponse) => {
          this.error.set(this.messageErreur(cause));
          this.releves.set([]);
          this.totalElements.set(0);
        }
      });
  }

  protected creer(event: SubmitEvent): void {
    event.preventDefault();
    if (!(event.currentTarget instanceof HTMLFormElement)) {
      this.error.set('Le formulaire de relevé est indisponible.');
      return;
    }

    const form = event.currentTarget;
    const data = new FormData(form);
    const dateValue = data.get('horodatage');
    const date = typeof dateValue === 'string' ? new Date(dateValue) : null;
    const nombre = (name: string): number => {
      const value = data.get(name);
      return typeof value === 'string' && value.trim() !== '' ? Number(value) : Number.NaN;
    };

    const payload: ReleveRequest = {
      stationId: this.stationId().trim(),
      horodatage: date && !Number.isNaN(date.getTime()) ? date.toISOString() : '',
      temperature: nombre('temperature'),
      humidite: nombre('humidite'),
      pression: nombre('pression'),
      vitesseVent: nombre('vitesseVent'),
      precipitation: nombre('precipitation')
    };

    if (!payload.stationId || !payload.horodatage ||
        ![payload.temperature, payload.humidite, payload.pression, payload.vitesseVent, payload.precipitation]
          .every(Number.isFinite)) {
      this.error.set('Vérifiez l’identifiant de station, la date et toutes les mesures.');
      return;
    }

    this.saving.set(true);
    this.error.set(null);
    this.success.set(null);
    this.http.post<Releve>('/api/releves', payload)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: releve => {
          this.success.set(
            releve.statut === 'A_VALIDER'
              ? 'Relevé envoyé : la station est momentanément indisponible et il reste à valider.'
              : 'Relevé enregistré avec succès.'
          );
          form.reset();
          this.charger(true);
        },
        error: (cause: HttpErrorResponse) => {
          this.error.set(this.messageErreur(cause));
        }
      });
  }

  private messageErreur(cause: HttpErrorResponse): string {
    if (cause.status === 0) {
      return 'La Gateway ne répond pas. Vérifiez Eureka, readings-service et la Gateway (port 8085).';
    }

    const body: unknown = cause.error;
    if (body && typeof body === 'object' && 'message' in body && typeof body.message === 'string') {
      return body.message;
    }

    return `Erreur HTTP ${cause.status} lors de la communication avec readings-service.`;
  }
}
