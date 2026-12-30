import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { StationApi } from '../../core/station-api';
import { Auth } from '../../core/auth';
import { StatsStations } from './stats-stations';
import { STATIONS_DEMO } from '../../core/demo-data';
import {
  Capteur, EtatCapteur, Station, StationRequest, TYPE_CAPTEUR_LABEL, TypeCapteur, UNITE_PAR_DEFAUT
} from '../../core/models';
import { Icon, IconName } from '../../shared/icon';

type Filtre = 'toutes' | 'actives' | 'inactives';

/**
 * Page Stations – branchée sur station-service via l'API Gateway (port 8080).
 * Si la Gateway ne répond pas, la page passe en mode démonstration :
 * les mêmes actions fonctionnent, mais seulement dans le navigateur.
 */
@Component({
  selector: 'app-stations',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, Icon, StatsStations],
  templateUrl: './stations.html',
  styleUrl: './stations.scss',
  host: { '(document:keydown.escape)': 'fermerFormulaire()' }
})
export class Stations {
  private readonly api = inject(StationApi);
  /** Utilisateur connecte (Keycloak) : seul l'admin peut creer, modifier, desactiver. */
  protected readonly auth = inject(Auth);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly typeLabel = TYPE_CAPTEUR_LABEL;
  protected readonly types = Object.keys(TYPE_CAPTEUR_LABEL) as TypeCapteur[];

  protected readonly stations = signal<Station[]>([]);
  protected readonly chargement = signal(true);
  protected readonly modeDemo = signal(false);
  protected readonly erreur = signal<string | null>(null);

  protected readonly recherche = signal('');
  protected readonly filtre = signal<Filtre>('toutes');
  protected readonly selectionId = signal<number | null>(null);

  protected readonly formulaire = signal<'creer' | 'modifier' | null>(null);
  protected readonly envoi = signal(false);
  protected readonly erreurFormulaire = signal<string | null>(null);
  protected readonly confirmerDesactivation = signal(false);
  protected readonly toast = signal<string | null>(null);
  private toastTimer?: ReturnType<typeof setTimeout>;

  protected readonly compteurs = computed(() => {
    const liste = this.stations();
    const actives = liste.filter(s => s.active).length;
    return { toutes: liste.length, actives, inactives: liste.length - actives };
  });

  protected readonly filtrees = computed(() => {
    const texte = this.recherche().trim().toLowerCase();
    const filtre = this.filtre();
    return this.stations()
      .filter(s => filtre === 'toutes' || (filtre === 'actives' ? s.active : !s.active))
      .filter(s => !texte || s.nom.toLowerCase().includes(texte) || s.ville.toLowerCase().includes(texte));
  });

  /** Chiffres de l'en-tête. */
  protected readonly resume = computed(() => {
    const liste = this.stations();
    const capteurs = liste.flatMap(s => s.capteurs);
    return {
      stations: liste.length,
      actives: liste.filter(s => s.active).length,
      capteurs: capteurs.length,
      enPanne: capteurs.filter(c => c.etat === 'EN_PANNE').length
    };
  });

  /** Pictogramme de chaque type de capteur. */
  protected readonly iconeType: Record<TypeCapteur, IconName> = {
    TEMPERATURE: 'thermometer',
    HUMIDITE: 'droplet',
    PRESSION: 'gauge',
    VENT: 'wind',
    PLUIE: 'rain'
  };

  protected readonly selection = computed(() => this.stations().find(s => s.id === this.selectionId()) ?? null);

  /** Positions sur une mini-carte (cadre de la Tunisie). */
  protected readonly points = computed(() =>
    this.stations().map(s => ({
      id: s.id,
      x: 20 + ((s.longitude - 7.4) / (11.8 - 7.4)) * 160,
      y: 16 + ((37.6 - s.latitude) / (37.6 - 30.2)) * 268,
      active: s.active
    }))
  );

  protected readonly form = this.fb.group({
    nom: ['', [Validators.required, Validators.maxLength(80)]],
    ville: ['', [Validators.required, Validators.maxLength(60)]],
    latitude: this.fb.control<number | null>(null, [Validators.required, Validators.min(-90), Validators.max(90)]),
    longitude: this.fb.control<number | null>(null, [Validators.required, Validators.min(-180), Validators.max(180)]),
    altitude: this.fb.control<number | null>(null),
    dateInstallation: ['']
  });

  protected readonly capteurForm = this.fb.group({
    type: this.fb.control<TypeCapteur>('TEMPERATURE'),
    unite: ['°C', Validators.required]
  });

  protected readonly aujourdhui = new Date().toISOString().slice(0, 10);

  constructor() {
    this.charger();
  }

  /* ---------------- Chargement ---------------- */

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.api.lister().subscribe({
      next: liste => {
        this.modeDemo.set(false);
        this.stations.set([...liste].sort((a, b) => a.id - b.id));
        this.selectionnerPremiere();
        this.chargement.set(false);
      },
      error: (err: HttpErrorResponse) => {
        if (StationApi.estIndisponible(err)) {
          this.modeDemo.set(true);
          this.stations.set(structuredClone(STATIONS_DEMO));
          this.selectionnerPremiere();
        } else {
          this.erreur.set(StationApi.message(err));
        }
        this.chargement.set(false);
      }
    });
  }

  private selectionnerPremiere(): void {
    if (!this.selection() && this.stations().length) {
      this.selectionId.set(this.stations()[0].id);
    }
  }

  protected selectionner(s: Station): void {
    this.selectionId.set(s.id);
    this.confirmerDesactivation.set(false);
    // Sur petit écran, le détail est sous la liste : on le fait défiler à l'écran.
    if (window.innerWidth <= 1180) {
      setTimeout(() => document.getElementById('st-detail')?.scrollIntoView({ behavior: 'smooth', block: 'start' }));
    }
  }

  /* ---------------- Création / modification ---------------- */

  protected ouvrirCreation(): void {
    this.form.reset({ nom: '', ville: '', latitude: null, longitude: null, altitude: null, dateInstallation: this.aujourdhui });
    this.erreurFormulaire.set(null);
    this.formulaire.set('creer');
  }

  protected ouvrirModification(s: Station): void {
    this.form.reset({
      nom: s.nom, ville: s.ville, latitude: s.latitude, longitude: s.longitude,
      altitude: s.altitude, dateInstallation: s.dateInstallation ?? ''
    });
    this.erreurFormulaire.set(null);
    this.formulaire.set('modifier');
  }

  protected fermerFormulaire(): void {
    this.formulaire.set(null);
  }

  protected invalide(champ: 'nom' | 'ville' | 'latitude' | 'longitude' | 'altitude' | 'dateInstallation'): boolean {
    const c = this.form.controls[champ];
    return c.invalid && (c.touched || c.dirty);
  }

  protected enregistrer(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const req: StationRequest = {
      nom: v.nom.trim(),
      ville: v.ville.trim(),
      latitude: Number(v.latitude),
      longitude: Number(v.longitude),
      altitude: v.altitude === null ? null : Number(v.altitude),
      dateInstallation: v.dateInstallation || null
    };
    const mode = this.formulaire();
    const cible = this.selection();

    if (this.modeDemo()) {
      // Mode démo : rien n'est envoyé à station-service, on le dit clairement.
      if (mode === 'creer') {
        const id = Math.max(0, ...this.stations().map(s => s.id)) + 1;
        this.apresEnregistrement({ id, ...req, active: true, capteurs: [] }, 'Mode démo : station créée dans le navigateur, non enregistrée');
      } else if (cible) {
        this.apresEnregistrement({ ...cible, ...req }, 'Mode démo : modification non enregistrée dans la base');
      }
      return;
    }

    this.envoi.set(true);
    this.erreurFormulaire.set(null);
    const requete = mode === 'creer' || !cible ? this.api.creer(req) : this.api.modifier(cible.id, req);
    requete.subscribe({
      next: s => this.apresEnregistrement(s, mode === 'creer' ? 'Station créée' : 'Modifications enregistrées'),
      error: (err: HttpErrorResponse) => {
        this.envoi.set(false);
        this.erreurFormulaire.set(StationApi.message(err));
      }
    });
  }

  private apresEnregistrement(station: Station, message: string): void {
    this.remplacer(station);
    this.selectionId.set(station.id);
    this.envoi.set(false);
    this.formulaire.set(null);
    this.notifier(message);
  }

  /* ---------------- Désactivation ---------------- */

  protected desactiver(s: Station): void {
    if (this.modeDemo()) {
      this.remplacer({ ...s, active: false });
      this.confirmerDesactivation.set(false);
      this.notifier('Station désactivée');
      return;
    }
    this.api.desactiver(s.id).subscribe({
      next: () => {
        this.remplacer({ ...s, active: false });
        this.confirmerDesactivation.set(false);
        this.notifier('Station désactivée');
      },
      error: (err: HttpErrorResponse) => this.erreur.set(StationApi.message(err))
    });
  }

  /* ---------------- Capteurs ---------------- */

  protected changerType(): void {
    const type = this.capteurForm.controls.type.value;
    this.capteurForm.controls.unite.setValue(UNITE_PAR_DEFAUT[type]);
  }

  protected ajouterCapteur(s: Station): void {
    if (this.capteurForm.invalid) {
      return;
    }
    const req = this.capteurForm.getRawValue();
    if (this.modeDemo()) {
      const id = Math.max(0, ...this.stations().flatMap(x => x.capteurs.map(c => c.id))) + 1;
      this.ajouterCapteurLocal(s, { id, ...req, etat: 'ACTIF', stationId: s.id });
      return;
    }
    this.api.ajouterCapteur(s.id, req).subscribe({
      next: c => this.ajouterCapteurLocal(s, c),
      error: (err: HttpErrorResponse) => this.erreur.set(StationApi.message(err))
    });
  }

  private ajouterCapteurLocal(s: Station, c: Capteur): void {
    this.remplacer({ ...s, capteurs: [...s.capteurs, c] });
    this.notifier(`Capteur ${this.typeLabel[c.type].toLowerCase()} ajouté`);
  }

  protected basculerEtat(s: Station, c: Capteur): void {
    const etat: EtatCapteur = c.etat === 'ACTIF' ? 'EN_PANNE' : 'ACTIF';
    const appliquer = (maj: Capteur) => {
      this.remplacer({ ...s, capteurs: s.capteurs.map(x => (x.id === maj.id ? maj : x)) });
      this.notifier(etat === 'ACTIF' ? 'Capteur remis en service' : 'Capteur signalé en panne');
    };
    if (this.modeDemo()) {
      appliquer({ ...c, etat });
      return;
    }
    this.api.changerEtatCapteur(c.id, etat).subscribe({
      next: appliquer,
      error: (err: HttpErrorResponse) => this.erreur.set(StationApi.message(err))
    });
  }

  protected capteursEnPanne(s: Station): number {
    return s.capteurs.filter(c => c.etat === 'EN_PANNE').length;
  }

  /* ---------------- Outils ---------------- */

  private remplacer(station: Station): void {
    this.stations.update(liste => {
      const existe = liste.some(s => s.id === station.id);
      const maj = existe ? liste.map(s => (s.id === station.id ? station : s)) : [...liste, station];
      return maj.sort((a, b) => a.id - b.id);
    });
  }

  private notifier(message: string): void {
    this.toast.set(message);
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this.toast.set(null), 3000);
  }
}
