import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';

import { Forecast, ForecastComparison } from './models';

@Injectable({ providedIn: 'root' })
export class ForecastApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/forecasts';

  lister(city: string): Observable<Forecast[]> {
    const params = new HttpParams().set('city', city).set('days', 7);
    return this.http.get<Forecast[]>(this.base, { params });
  }

  actualiser(city: string): Observable<Forecast[]> {
    const params = new HttpParams().set('city', city);
    return this.http.post<Forecast[]>(`${this.base}/refresh`, null, { params });
  }

  comparer(city: string, date: string): Observable<ForecastComparison> {
    const params = new HttpParams().set('city', city).set('date', date);
    return this.http.get<ForecastComparison>(`${this.base}/compare`, { params });
  }

  charger(city: string): Observable<Forecast[]> {
    return this.lister(city).pipe(
      catchError((err: unknown) =>
        err instanceof HttpErrorResponse && err.status === 404
          ? this.actualiser(city)
          : throwError(() => err)
      )
    );
  }

  static previsionsEnCache(err: unknown): Forecast[] {
    if (!(err instanceof HttpErrorResponse)) {
      return [];
    }

    const body: unknown = err.error;
    if (
      typeof body !== 'object'
      || body === null
      || !('lastStoredForecasts' in body)
      || !Array.isArray(body.lastStoredForecasts)
    ) {
      return [];
    }

    return body.lastStoredForecasts.filter(ForecastApi.estPrevision);
  }

  static estIndisponible(err: unknown): boolean {
    return err instanceof HttpErrorResponse
      && [0, 500, 502, 503, 504].includes(err.status);
  }

  private static estPrevision(value: unknown): value is Forecast {
    return typeof value === 'object'
      && value !== null
      && 'city' in value
      && typeof value.city === 'string'
      && 'forecastDate' in value
      && typeof value.forecastDate === 'string'
      && 'tempMin' in value
      && typeof value.tempMin === 'number'
      && 'tempMax' in value
      && typeof value.tempMax === 'number'
      && 'precipitation' in value
      && typeof value.precipitation === 'number'
      && 'windSpeed' in value
      && typeof value.windSpeed === 'number';
  }

  static message(err: unknown): string {
    if (!(err instanceof HttpErrorResponse)) {
      return 'Une erreur inattendue est survenue.';
    }

    const body: unknown = err.error;
    if (typeof body === 'object' && body !== null) {
      if ('detail' in body && typeof body.detail === 'string') {
        return body.detail;
      }
      if ('message' in body && typeof body.message === 'string') {
        return body.message;
      }
    }

    if (ForecastApi.estIndisponible(err)) {
      return 'forecast-service ne répond pas. Vérifiez qu’il est démarré sur le port 8085.';
    }
    if (err.status === 404) {
      return 'Aucune prévision disponible pour cette ville.';
    }
    if (err.status === 400) {
      return 'La demande de prévision est invalide.';
    }
    return `Erreur ${err.status} lors de la communication avec forecast-service.`;
  }
}
