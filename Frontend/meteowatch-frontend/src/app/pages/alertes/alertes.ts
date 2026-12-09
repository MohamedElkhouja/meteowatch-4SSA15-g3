import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { AlertApi, AlerteRequest, AlerteVue, Panne } from '../../core/alert-api';
import { ALERTES_DEMO } from '../../core/demo-data';
import { NIVEAU_LABEL, Niveau } from '../../core/models';
import { DemoBanner } from '../../shared/demo-banner';
import { Icon } from '../../shared/icon';

type Filtre = 'TOUTES' | Niveau;

/**
 * Page Alertes – branchée sur alert-service via l'API Gateway (CRUD complet).
 * Si le service ne répond pas, la page indique pourquoi (fallback du circuit
 * breaker ou Gateway arrêtée) et affiche les données de démonstration.
 */
@Component({
  selector: 'app-alertes',
  imports: [DatePipe, ReactiveFormsModule, DemoBanner, Icon],
  templateUrl: './alertes.html',
  styleUrl: './alertes.scss',
  host: { '(document:keydown.escape)': 'fermerFormulaire()' }
})
export class Alertes {
  private readonly api = inject(AlertApi);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly niveauLabel = NIVEAU_LABEL;
  protected readonly niveaux: Niveau[] = ['ROUGE', 'ORANGE', 'JAUNE', 'VERT'];

  protected readonly alertes = signal<AlerteVue[]>([]);
  protected readonly chargement = signal(true);
  protected readonly modeDemo = signal(false);
  protected readonly panne = signal<Panne>(null);
  protected readonly messagePanne = signal<string | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly filtre = signal<Filtre>('TOUTES');
  protected readonly voirCloturees = signal(false);

  protected readonly formulaire = signal<'creer' | 'modifier' | null>(null);
  protected readonly cible = signal<AlerteVue | null>(null);
  protected readonly envoi = signal(false);
  protected readonly erreurFormulaire = signal<string | null>(null);
  protected readonly aSupprimer = signal<number | null>(null);
  protected readonly aCloturer = signal<number | null>(null);
  protected readonly toast = signal<string | null>(null);
  private toastTimer?: ReturnType<typeof setTimeout>;

  protected readonly form = this.fb.group({
    titre: ['', [Validators.required, Validators.maxLength(120)]],
    description: ['', [Validators.maxLength(1000)]],
    niveau: this.fb.control<Niveau>('JAUNE'),
    emailAdmin: ['', [Validators.email]]
  });

  protected readonly ouvertes = computed(() => this.alertes().filter(a => a.statut === 'OUVERTE'));
  protected readonly nbCloturees = computed(() => this.alertes().length - this.ouvertes().length);

  protected readonly visibles = computed(() =>
    this.alertes()
      .filter(a => this.voirCloturees() || a.statut === 'OUVERTE')
      .filter(a => this.filtre() === 'TOUTES' || a.niveau === this.filtre())
  );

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
        this.panne.set(null);
        this.messagePanne.set(null);
        this.alertes.set(liste);
        this.chargement.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.passerEnDemo(err);
        this.chargement.set(false);
      }
    });
  }

  private passerEnDemo(err: HttpErrorResponse): void {
    this.panne.set(AlertApi.panne(err) ?? 'gateway');
    this.messagePanne.set(AlertApi.message(err));
    if (!this.modeDemo()) {
      this.modeDemo.set(true);
      this.alertes.set(structuredClone(ALERTES_DEMO));
    }
  }

  protected compter(n: Niveau): number {
    return this.ouvertes().filter(a => a.niveau === n).length;
  }

  /* ---------------- Création / modification ---------------- */

  protected ouvrirCreation(): void {
    this.cible.set(null);
    this.form.reset({ titre: '', description: '', niveau: 'JAUNE', emailAdmin: '' });
    this.erreurFormulaire.set(null);
    this.formulaire.set('creer');
  }

  protected ouvrirModification(a: AlerteVue): void {
    this.cible.set(a);
    this.form.reset({ titre: a.phenomene, description: a.message, niveau: a.niveau, emailAdmin: a.emailAdmin ?? '' });
    this.erreurFormulaire.set(null);
    this.formulaire.set('modifier');
  }

  protected fermerFormulaire(): void {
    this.formulaire.set(null);
  }

  protected invalide(champ: 'titre' | 'description' | 'emailAdmin'): boolean {
    const c = this.form.controls[champ];
    return c.invalid && (c.touched || c.dirty);
  }

  protected enregistrer(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const req: AlerteRequest = {
      titre: v.titre.trim(),
      description: v.description.trim() || null,
      niveau: v.niveau,
      emailAdmin: v.emailAdmin.trim() || null
    };
    const mode = this.formulaire();
    const cible = this.cible();

    if (this.modeDemo()) {
      const id = mode === 'modifier' && cible ? cible.id : Math.max(0, ...this.alertes().map(a => a.id)) + 1;
      const vue = AlertApi.versAlerte({ id, ...req, dateCreation: new Date().toISOString() });
      const resultat = mode === 'modifier' && cible
        ? { ...vue, region: cible.region, debut: cible.debut, fin: cible.fin, statut: cible.statut }
        : vue;
      this.apresEnregistrement(resultat, mode === 'creer' ? 'Alerte créée (démonstration)' : 'Alerte modifiée (démonstration)');
      return;
    }

    this.envoi.set(true);
    this.erreurFormulaire.set(null);
    const requete = mode === 'modifier' && cible ? this.api.modifier(cible.id, req) : this.api.creer(req);
    requete.subscribe({
      next: a => this.apresEnregistrement(a, mode === 'creer' ? 'Alerte créée' : 'Alerte modifiée'),
      error: (err: HttpErrorResponse) => {
        this.envoi.set(false);
        this.erreurFormulaire.set(AlertApi.message(err));
      }
    });
  }

  private apresEnregistrement(a: AlerteVue, message: string): void {
    this.alertes.update(liste => {
      const existe = liste.some(x => x.id === a.id);
      return existe ? liste.map(x => (x.id === a.id ? a : x)) : [a, ...liste];
    });
    this.envoi.set(false);
    this.formulaire.set(null);
    this.notifier(message);
  }

  /* ---------------- Suppression ---------------- */

  protected supprimer(a: AlerteVue): void {
    const retirer = () => {
      this.alertes.update(liste => liste.filter(x => x.id !== a.id));
      this.aSupprimer.set(null);
      this.notifier('Alerte supprimée');
    };
    if (this.modeDemo()) {
      retirer();
      return;
    }
    this.api.supprimer(a.id).subscribe({
      next: retirer,
      error: (err: HttpErrorResponse) => {
        this.aSupprimer.set(null);
        this.erreur.set(AlertApi.message(err));
      }
    });
  }

  /* ---------------- Clôture ---------------- */

  /** Clôture l'alerte dans alert-service (PUT /api/alertes/{id}/cloture), ou localement en démonstration. */
  protected cloturer(a: AlerteVue): void {
    const appliquer = (maj: AlerteVue) => {
      this.alertes.update(liste => liste.map(x => (x.id === maj.id ? maj : x)));
      this.aCloturer.set(null);
      this.notifier('Alerte clôturée');
    };
    if (this.modeDemo()) {
      appliquer({ ...a, statut: 'CLOTUREE', fin: a.fin || new Date().toISOString() });
      return;
    }
    this.api.cloturer(a.id).subscribe({
      next: appliquer,
      error: (err: HttpErrorResponse) => {
        this.aCloturer.set(null);
        this.erreur.set(AlertApi.message(err));
        if (err.status === 409) {
          this.charger();
        }
      }
    });
  }

  /** Rouvre une alerte clôturée (PUT /api/alertes/{id}/reouverture), ou localement en démonstration. */
  protected rouvrir(a: AlerteVue): void {
    const appliquer = (maj: AlerteVue) => {
      this.alertes.update(liste => liste.map(x => (x.id === maj.id ? maj : x)));
      this.notifier('Alerte rouverte');
    };
    if (this.modeDemo()) {
      appliquer({ ...a, statut: 'OUVERTE', fin: '' });
      return;
    }
    this.api.rouvrir(a.id).subscribe({
      next: appliquer,
      error: (err: HttpErrorResponse) => {
        this.erreur.set(AlertApi.message(err));
        if (err.status === 409) {
          this.charger();
        }
      }
    });
  }

  private notifier(message: string): void {
    this.toast.set(message);
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this.toast.set(null), 3000);
  }
}
