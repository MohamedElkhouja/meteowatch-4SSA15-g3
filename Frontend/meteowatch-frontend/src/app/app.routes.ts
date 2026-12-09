import { Routes } from '@angular/router';

/**
 * Une route par microservice. Chaque page est chargée à la demande (lazy loading).
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'tableau-de-bord' },
  {
    path: 'tableau-de-bord',
    title: 'Tableau de bord – MeteoWatch',
    loadComponent: () => import('./pages/dashboard/dashboard').then(m => m.Dashboard)
  },
  {
    path: 'stations',
    title: 'Stations – MeteoWatch',
    loadComponent: () => import('./pages/stations/stations').then(m => m.Stations)
  },
  {
    path: 'releves',
    title: 'Relevés – MeteoWatch',
    loadComponent: () => import('./pages/releves/releves').then(m => m.Releves)
  },
  {
    path: 'alertes',
    title: 'Alertes – MeteoWatch',
    loadComponent: () => import('./pages/alertes/alertes').then(m => m.Alertes)
  },
  {
    path: 'previsions',
    title: 'Prévisions – MeteoWatch',
    loadComponent: () => import('./pages/previsions/previsions').then(m => m.Previsions)
  },
  {
    path: 'notifications',
    title: 'Notifications – MeteoWatch',
    loadComponent: () => import('./pages/notifications/notifications').then(m => m.Notifications)
  },
  {
    path: 'utilisateurs',
    title: 'Utilisateurs – MeteoWatch',
    loadComponent: () => import('./pages/utilisateurs/utilisateurs').then(m => m.Utilisateurs)
  },
  { path: '**', redirectTo: 'tableau-de-bord' }
];
