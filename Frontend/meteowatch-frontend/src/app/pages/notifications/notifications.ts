import { Component, computed, signal } from '@angular/core';
import { DatePipe } from '@angular/common';

import { NOTIFICATIONS_DEMO } from '../../core/demo-data';
import { Notification } from '../../core/models';
import { DemoBanner } from '../../shared/demo-banner';
import { Icon } from '../../shared/icon';

type Filtre = 'toutes' | 'non-lues';

/** Page Notifications – à brancher sur notification-service (MongoDB + RabbitMQ). */
@Component({
  selector: 'app-notifications',
  imports: [DatePipe, DemoBanner, Icon],
  templateUrl: './notifications.html',
  styleUrl: './notifications.scss'
})
export class Notifications {
  protected readonly notifications = signal<Notification[]>(structuredClone(NOTIFICATIONS_DEMO));
  protected readonly filtre = signal<Filtre>('toutes');

  protected readonly nonLues = computed(() => this.notifications().filter(n => !n.lue).length);
  protected readonly visibles = computed(() =>
    this.filtre() === 'toutes' ? this.notifications() : this.notifications().filter(n => !n.lue)
  );

  protected marquerLue(n: Notification): void {
    this.notifications.update(l => l.map(x => (x.id === n.id ? { ...x, lue: true } : x)));
  }

  protected toutMarquer(): void {
    this.notifications.update(l => l.map(x => ({ ...x, lue: true })));
  }
}
