import {
  Alerte, Notification, PrevisionJour, Releve, Station, Utilisateur, VigilanceRegion, Ciel
} from './models';

/*
 * Données de démonstration.
 * Elles servent tant que le microservice correspondant n'est pas branché.
 * Chaque membre remplace ces données par un appel HTTP à son service (via la Gateway).
 */

/** Date du jour décalée de n jours / heures, au format ISO. */
function ilYa(heures: number): string {
  return new Date(Date.now() - heures * 3_600_000).toISOString();
}

function dansJours(jours: number): string {
  const d = new Date();
  d.setDate(d.getDate() + jours);
  return d.toISOString();
}

/** Stations réelles du réseau tunisien (coordonnées approximatives). */
export const STATIONS_DEMO: Station[] = [
  st(1, 'Tunis-Carthage', 'Tunis', 36.851, 10.227, 4, '2019-03-15', true),
  st(2, 'Bizerte', 'Bizerte', 37.245, 9.791, 3, '2020-06-02', true),
  st(3, 'Nabeul', 'Nabeul', 36.456, 10.735, 25, '2021-01-20', true),
  st(4, 'Jendouba', 'Jendouba', 36.484, 8.803, 143, '2018-11-08', true),
  st(5, 'Le Kef', 'Le Kef', 36.133, 8.700, 518, '2017-09-30', true),
  st(6, 'Monastir-Skanès', 'Monastir', 35.758, 10.755, 3, '2019-05-11', true),
  st(7, 'Kairouan', 'Kairouan', 35.667, 10.100, 68, '2022-02-14', true),
  st(8, 'Sfax-Thyna', 'Sfax', 34.717, 10.691, 21, '2018-04-03', true),
  st(9, 'Gabès', 'Gabès', 33.876, 10.103, 4, '2020-10-19', false),
  st(10, 'Djerba-Zarzis', 'Médenine', 33.875, 10.775, 5, '2021-07-07', true),
  st(11, 'Tozeur-Nefta', 'Tozeur', 33.940, 8.111, 87, '2023-03-01', true),
  st(12, 'Tataouine', 'Tataouine', 32.933, 10.450, 210, '2024-01-25', true)
];

function st(id: number, nom: string, ville: string, latitude: number, longitude: number,
            altitude: number, dateInstallation: string, active: boolean): Station {
  const types = ['TEMPERATURE', 'HUMIDITE', 'PRESSION', 'VENT', 'PLUIE'] as const;
  const unites = ['°C', '%', 'hPa', 'km/h', 'mm'];
  const nb = 3 + (id % 3);
  const capteurs = types.slice(0, nb).map((type, i) => ({
    id: id * 10 + i,
    type,
    unite: unites[i],
    etat: (id === 4 && i === 3) || (id === 9 && i === 0) ? 'EN_PANNE' as const : 'ACTIF' as const,
    stationId: id
  }));
  return { id, nom, ville, latitude, longitude, altitude, dateInstallation, active, capteurs };
}

/** Vigilance du jour, gouvernorats classés du nord au sud. */
export const VIGILANCE_DEMO: VigilanceRegion[] = [
  { gouvernorat: 'Bizerte', niveau: 'ORANGE', temperature: 14, phenomene: 'Pluies orageuses' },
  { gouvernorat: 'Jendouba', niveau: 'JAUNE', temperature: 11, phenomene: 'Pluies' },
  { gouvernorat: 'Tunis', niveau: 'JAUNE', temperature: 16, phenomene: 'Rafales de vent' },
  { gouvernorat: 'Nabeul', niveau: 'ORANGE', temperature: 17, phenomene: 'Pluies orageuses' },
  { gouvernorat: 'Le Kef', niveau: 'VERT', temperature: 9, phenomene: 'Temps frais' },
  { gouvernorat: 'Sousse', niveau: 'JAUNE', temperature: 18, phenomene: 'Mer agitée' },
  { gouvernorat: 'Kairouan', niveau: 'VERT', temperature: 16, phenomene: 'Nuageux' },
  { gouvernorat: 'Sfax', niveau: 'VERT', temperature: 19, phenomene: 'Éclaircies' },
  { gouvernorat: 'Gafsa', niveau: 'VERT', temperature: 15, phenomene: 'Ensoleillé' },
  { gouvernorat: 'Gabès', niveau: 'VERT', temperature: 20, phenomene: 'Ensoleillé' },
  { gouvernorat: 'Tozeur', niveau: 'VERT', temperature: 19, phenomene: 'Ensoleillé' },
  { gouvernorat: 'Tataouine', niveau: 'VERT', temperature: 21, phenomene: 'Ensoleillé' }
];

/** Température sur 24 h à Tunis-Carthage : prévision et relevé réel. */
export const HEURES_24 = ['00h', '02h', '04h', '06h', '08h', '10h', '12h', '14h', '16h', '18h', '20h', '22h'];
export const TEMP_PREVUE_TUNIS = [11, 10, 9.5, 9, 11, 14, 16.5, 17.5, 16.5, 14, 12.5, 11.5];
export const TEMP_RELEVEE_TUNIS = [11.4, 10.6, 9.8, 9.6, 12.1, 14.9, 17.2, 18.4, 16.8, 13.6, 12.2, 11.1];

/** Relevés des dernières 24 h pour une station (générés de façon déterministe). */
export function relevesDemo(station: string, base: number): Releve[] {
  return HEURES_24.map((_, i) => {
    const h = 22 - i * 2;
    const vague = Math.sin(((24 - h) / 24) * Math.PI * 2 - 1.2);
    return {
      station,
      date: ilYa(h),
      temperature: round(base + vague * 4),
      humidite: Math.round(68 - vague * 14),
      pression: round(1014 - i * 0.4, 1),
      vent: Math.round(14 + Math.abs(vague) * 18),
      pluie: i > 6 && i < 10 && base < 17 ? round(0.4 * (i - 6), 1) : 0
    };
  });
}

function round(v: number, d = 1): number {
  const f = 10 ** d;
  return Math.round(v * f) / f;
}

export const ALERTES_DEMO: Alerte[] = [
  { id: 41, region: 'Nabeul', niveau: 'ORANGE', phenomene: 'Pluies orageuses', debut: ilYa(3), fin: dansJours(1), statut: 'OUVERTE',
    message: 'Cumuls de 40 à 60 mm attendus sur le Cap Bon, risque de crues des oueds.' },
  { id: 40, region: 'Bizerte', niveau: 'ORANGE', phenomene: 'Pluies orageuses', debut: ilYa(5), fin: dansJours(1), statut: 'OUVERTE',
    message: 'Orages localement forts accompagnés de grêle sur le littoral nord.' },
  { id: 39, region: 'Tunis', niveau: 'JAUNE', phenomene: 'Rafales de vent', debut: ilYa(8), fin: dansJours(0), statut: 'OUVERTE',
    message: 'Rafales de 60 à 70 km/h sur le Grand Tunis.' },
  { id: 38, region: 'Sousse', niveau: 'JAUNE', phenomene: 'Mer agitée', debut: ilYa(10), fin: dansJours(1), statut: 'OUVERTE',
    message: 'Mer agitée à très agitée, vagues de 3 m au large.' },
  { id: 37, region: 'Jendouba', niveau: 'JAUNE', phenomene: 'Pluies', debut: ilYa(20), fin: dansJours(0), statut: 'OUVERTE',
    message: 'Pluies continues sur les hauteurs de Aïn Draham.' },
  { id: 36, region: 'Kasserine', niveau: 'JAUNE', phenomene: 'Gel', debut: ilYa(52), fin: ilYa(40), statut: 'CLOTUREE',
    message: 'Gelées matinales sur les hauteurs.' },
  { id: 35, region: 'Tozeur', niveau: 'ROUGE', phenomene: 'Vent de sable', debut: ilYa(140), fin: ilYa(120), statut: 'CLOTUREE',
    message: 'Visibilité inférieure à 200 m sur les routes du Jérid.' }
];

/** Prévisions sur 7 jours, par ville. */
export const VILLES_PREVISION = ['Tunis', 'Bizerte', 'Nabeul', 'Sousse', 'Sfax', 'Tozeur'];

export function previsionsDemo(ville: string): PrevisionJour[] {
  const profil: Record<string, { min: number; max: number; humide: boolean }> = {
    Tunis: { min: 9, max: 17, humide: true },
    Bizerte: { min: 9, max: 15, humide: true },
    Nabeul: { min: 10, max: 17, humide: true },
    Sousse: { min: 10, max: 18, humide: false },
    Sfax: { min: 9, max: 19, humide: false },
    Tozeur: { min: 6, max: 20, humide: false }
  };
  const p = profil[ville] ?? profil['Tunis'];
  const cielsHumides: Ciel[] = ['storm', 'rain', 'cloud', 'cloudSun', 'sun', 'cloudSun', 'rain'];
  const cielsSecs: Ciel[] = ['cloudSun', 'sun', 'sun', 'cloudSun', 'sun', 'sun', 'cloud'];
  const precipitationByCiel: Record<Ciel, number> = {
    sun: 0,
    cloud: 2,
    cloudSun: 0.5,
    rain: 12,
    storm: 24
  };
  return Array.from({ length: 7 }, (_, j) => {
    const ciel = (p.humide ? cielsHumides : cielsSecs)[j];
    const ecart = [0, -1, 0, 1, 2, 1, -1][j];
    return {
      date: dansJours(j),
      ciel,
      min: p.min + ecart,
      max: p.max + ecart + (ciel === 'sun' ? 1 : 0),
      precipitation: precipitationByCiel[ciel],
      vent: 12 + ((j * 7) % 20)
    };
  });
}

/** Comparaison prévision / relevé des derniers jours (pour la page Prévisions). */
export function comparaisonDemo(ville: string): { date: string; prevu: number; reel: number }[] {
  const base = (previsionsDemo(ville)[0]?.max ?? 16);
  const ecarts = [0.6, -1.2, 0.3, 1.8, -0.4];
  return ecarts.map((e, i) => ({ date: dansJours(-(5 - i)), prevu: base - 1 + (i % 2), reel: round(base - 1 + (i % 2) + e) }));
}

export const NOTIFICATIONS_DEMO: Notification[] = [
  { id: 12, titre: 'Vigilance orange – Nabeul', message: 'Pluies orageuses jusqu\'à demain soir. Évitez les abords des oueds.',
    canal: 'PUSH', date: ilYa(2.8), lue: false, niveau: 'ORANGE' },
  { id: 11, titre: 'Vigilance orange – Bizerte', message: 'Orages forts avec grêle sur le littoral nord.',
    canal: 'EMAIL', date: ilYa(4.9), lue: false, niveau: 'ORANGE' },
  { id: 10, titre: 'Vigilance jaune – Tunis', message: 'Rafales de 60 à 70 km/h attendues cet après-midi.',
    canal: 'PUSH', date: ilYa(7.5), lue: false, niveau: 'JAUNE' },
  { id: 9, titre: 'Nouvelle station disponible', message: 'La station Tataouine transmet désormais ses relevés.',
    canal: 'EMAIL', date: ilYa(26), lue: true, niveau: 'VERT' },
  { id: 8, titre: 'Fin de vigilance – Kasserine', message: 'La vigilance jaune pour gel est levée.',
    canal: 'PUSH', date: ilYa(40), lue: true, niveau: 'VERT' },
  { id: 7, titre: 'Vigilance jaune – Kasserine', message: 'Gelées matinales attendues sur les hauteurs.',
    canal: 'EMAIL', date: ilYa(52), lue: true, niveau: 'JAUNE' },
  { id: 6, titre: 'Vigilance rouge – Tozeur', message: 'Vent de sable : visibilité inférieure à 200 m.',
    canal: 'PUSH', date: ilYa(140), lue: true, niveau: 'ROUGE' }
];

export const UTILISATEURS_DEMO: Utilisateur[] = [
  { id: 1, nom: 'Maha Hammami', email: 'maha.hammami@meteowatch.tn', role: 'ADMIN', regions: ['Tunis'], actif: true },
  { id: 2, nom: 'Linda Nebily', email: 'linda.nebily@meteowatch.tn', role: 'METEOROLOGUE', regions: ['Tunis', 'Nabeul'], actif: true },
  { id: 3, nom: 'Chaima Amri', email: 'chaima.amri@meteowatch.tn', role: 'ADMIN', regions: ['Sousse'], actif: true },
  { id: 4, nom: 'Ramzi Ben Hmida', email: 'ramzi.benhmida@meteowatch.tn', role: 'METEOROLOGUE', regions: ['Sfax', 'Gabès'], actif: true },
  { id: 5, nom: 'Amine Arfaoui', email: 'amine.arfaoui@meteowatch.tn', role: 'METEOROLOGUE', regions: ['Bizerte'], actif: true },
  { id: 6, nom: 'Mohamed Taher Elkhouja', email: 'mt.elkhouja@meteowatch.tn', role: 'ADMIN', regions: ['Monastir'], actif: true },
  { id: 7, nom: 'Sami Trabelsi', email: 'sami.trabelsi@gmail.com', role: 'USER', regions: ['Nabeul', 'Tunis'], actif: true },
  { id: 8, nom: 'Ines Gharbi', email: 'ines.gharbi@gmail.com', role: 'USER', regions: ['Bizerte'], actif: true },
  { id: 9, nom: 'Youssef Jaziri', email: 'y.jaziri@outlook.com', role: 'USER', regions: ['Tozeur'], actif: false },
  { id: 10, nom: 'Nour Ben Salah', email: 'nour.bensalah@gmail.com', role: 'USER', regions: ['Sfax', 'Sousse', 'Monastir'], actif: true }
];
