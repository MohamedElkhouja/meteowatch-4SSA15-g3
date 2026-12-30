/* ---------- station-service (Maha Hammami) : contrat de l'API ---------- */
export type TypeCapteur = 'TEMPERATURE' | 'HUMIDITE' | 'PRESSION' | 'VENT' | 'PLUIE';
export type EtatCapteur = 'ACTIF' | 'EN_PANNE';

export interface Capteur {
  id: number;
  type: TypeCapteur;
  unite: string;
  etat: EtatCapteur;
  stationId?: number;
}

export interface Station {
  id: number;
  nom: string;
  ville: string;
  latitude: number;
  longitude: number;
  altitude: number | null;
  dateInstallation: string | null;
  active: boolean;
  capteurs: Capteur[];
}

export interface StationRequest {
  nom: string;
  ville: string;
  latitude: number;
  longitude: number;
  altitude: number | null;
  dateInstallation: string | null;
}

export interface CapteurRequest {
  type: TypeCapteur;
  unite: string;
}

/* ---------- autres microservices (données de démonstration) ---------- */
export type Niveau = 'VERT' | 'JAUNE' | 'ORANGE' | 'ROUGE';

export interface VigilanceRegion {
  gouvernorat: string;
  niveau: Niveau;
  temperature: number;
  phenomene: string;
}

export interface Releve {
  station: string;
  date: string;
  temperature: number;
  humidite: number;
  pression: number;
  vent: number;
  pluie: number;
}

export interface Alerte {
  id: number;
  region: string;
  niveau: Niveau;
  phenomene: string;
  debut: string;
  fin: string;
  statut: 'OUVERTE' | 'CLOTUREE';
  message: string;
}

export type Ciel = 'sun' | 'cloud' | 'cloudSun' | 'rain' | 'storm';

export interface PrevisionJour {
  date: string;
  ciel: Ciel;
  min: number;
  max: number;
  precipitation: number;
  vent: number;
}

export interface Forecast {
  city: string;
  forecastDate: string;
  tempMin: number;
  tempMax: number;
  precipitation: number;
  windSpeed: number;
}

export interface ForecastComparison {
  city: string;
  date: string;
  forecastTempMin: number | null;
  forecastTempMax: number | null;
  observedTemp: number | null;
  gap: number | null;
  readingsAvailable: boolean;
}

export interface Notification {
  id: number | string;
  titre: string;
  message: string;
  canal: 'EMAIL' | 'PUSH';
  date: string;
  lue: boolean;
  niveau: Niveau;
}

export type Canal = 'EMAIL' | 'PUSH';

export interface Profil {
  id: number;
  keycloakId: string;
  nom: string | null;
  email: string | null;
  telephone: string | null;
}

export interface ProfilRequest {
  nom: string;
  email: string;
  telephone: string | null;
}

export interface VilleFavorite {
  id: number;
  ville: string;
}

export interface AbonnementRequest {
  region: string;
  niveauMin: Niveau;
  canal: Canal;
  actif: boolean;
}

export interface Abonnement extends AbonnementRequest {
  id: number;
}

/** Vue administrateur : profil et abonnements. */
export interface Utilisateur extends Profil {
  abonnements: Abonnement[];
}

/** Libellés lisibles, partagés par toutes les pages. */
export const NIVEAU_LABEL: Record<Niveau, string> = {
  VERT: 'Vert',
  JAUNE: 'Jaune',
  ORANGE: 'Orange',
  ROUGE: 'Rouge'
};

export const TYPE_CAPTEUR_LABEL: Record<TypeCapteur, string> = {
  TEMPERATURE: 'Température',
  HUMIDITE: 'Humidité',
  PRESSION: 'Pression',
  VENT: 'Vent',
  PLUIE: 'Pluie'
};

export const UNITE_PAR_DEFAUT: Record<TypeCapteur, string> = {
  TEMPERATURE: '°C',
  HUMIDITE: '%',
  PRESSION: 'hPa',
  VENT: 'km/h',
  PLUIE: 'mm'
};
