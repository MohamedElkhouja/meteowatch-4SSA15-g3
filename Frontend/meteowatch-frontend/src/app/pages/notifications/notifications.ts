import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';

import { Notification } from '../../core/models';
import { Icon } from '../../shared/icon';

type Filtre = 'toutes' | 'non-lues';

interface NotificationApi {
  id: string;
  title: string;
  message: string;
  channel: 'EMAIL' | 'PUSH';
  read: boolean;
  createdAt: string;
}

/** Page Notifications – branchée sur notification-service. */
@Component({
  selector: 'app-notifications',
  imports: [DatePipe, Icon],
  templateUrl: './notifications.html',
  styleUrl: './notifications.scss'
})
export class Notifications {
  private readonly http = inject(HttpClient);
  private readonly options = { headers: { 'X-User-Id': 'demo' } };

  protected readonly notifications = signal<Notification[]>([]);
  protected readonly filtre = signal<Filtre>('toutes');

  protected readonly nonLues = computed(() => this.notifications().filter(n => !n.lue).length);
  protected readonly visibles = computed(() =>
    this.filtre() === 'toutes' ? this.notifications() : this.notifications().filter(n => !n.lue)
  );

  constructor() {
    this.http.get<NotificationApi[]>('/api/notifications/me', this.options).subscribe({
      next: liste => this.notifications.set(liste.map(n => ({
        id: n.id,
        titre: n.title,
        message: n.message,
        canal: n.channel,
        // MongoDB trajja3 UTC bla "Z"
        date: /Z|\+\d\d:\d\d$/.test(n.createdAt) ? n.createdAt : n.createdAt + 'Z',
        lue: n.read,
        niveau: 'vert' as Notification['niveau']
      }))),
      error: err => console.error('notification-service indisponible', err)
    });
  }

  protected marquerLue(n: Notification): void {
    this.http.patch(`/api/notifications/${n.id}/read`, {}, this.options).subscribe(() =>
      this.notifications.update(l => l.map(x => (x.id === n.id ? { ...x, lue: true } : x)))
    );
  }

  protected toutMarquer(): void {
    this.notifications().filter(n => !n.lue).forEach(n => this.marquerLue(n));
  }
}