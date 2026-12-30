import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable, forkJoin } from 'rxjs';

import { Auth } from '../../core/auth';
import {
  Abonnement, AbonnementRequest, Canal, NIVEAU_LABEL, Niveau, Profil, Utilisateur, VilleFavorite
} from '../../core/models';
import { UserApi } from '../../core/user-api';
import { Icon } from '../../shared/icon';

/** Page Utilisateurs et abonnements – branchée sur user-service via l'API Gateway. */
@Component({
  selector: 'app-utilisateurs',
  imports: [ReactiveFormsModule, Icon],
  templateUrl: './utilisateurs.html',
  styleUrl: './utilisateurs.scss'
})
export class Utilisateurs {
  private readonly api = inject(UserApi);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly auth = inject(Auth);

  protected readonly niveauLabel = NIVEAU_LABEL;
  protected readonly niveaux: Niveau[] = ['VERT', 'JAUNE', 'ORANGE', 'ROUGE'];
  protected readonly canaux: Canal[] = ['EMAIL', 'PUSH'];

  protected readonly profil = signal<Profil | null>(null);
  protected readonly favoris = signal<VilleFavorite[]>([]);
  protected readonly abonnements = signal<Abonnement[]>([]);
  protected readonly utilisateurs = signal<Utilisateur[]>([]);
  protected readonly recherche = signal('');

  protected readonly chargement = signal(true);
  protected readonly envoi = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly toast = signal<string | null>(null);
  private toastTimer?: ReturnType<typeof setTimeout>;

  protected readonly formProfil = this.fb.group({
    nom: ['', [Validators.required, Validators.pattern(/\S/)]],
    email: ['', [Validators.required, Validators.email]],
    telephone: ['', [Validators.pattern(/^\+?[0-9 ]{8,20}$/)]]
  });

  protected readonly formFavori = this.fb.group({
    ville: ['', [Validators.required, Validators.pattern(/\S/)]]
  });

  protected readonly formAbonnement = this.fb.group({
    region: ['', [Validators.required, Validators.pattern(/\S/)]],
    niveauMin: this.fb.control<Niveau>('ORANGE'),
    canal: this.fb.control<Canal>('EMAIL')
  });

  protected readonly visibles = computed(() => {
    const t = this.recherche().trim().toLowerCase();
    return this.utilisateurs().filter(u => `${u.nom ?? ''} ${u.email ?? ''}`.toLowerCase().includes(t));
  });

  constructor() {
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    forkJoin({
      profil: this.api.profil(),
      favoris: this.api.favoris(),
      abonnements: this.api.abonnements()
    }).subscribe({
      next: r => {
        this.afficherProfil(r.profil);
        this.favoris.set(r.favoris);
        this.abonnements.set(r.abonnements);
        this.chargement.set(false);
        this.chargerListe();
      },
      error: (err: HttpErrorResponse) => {
        this.erreur.set(UserApi.message(err));
        this.chargement.set(false);
      }
    });
  }

  /** Liste de tous les utilisateurs, pour un administrateur seulement. */
  private chargerListe(): void {
    if (!this.auth.estAdmin) {
      return;
    }
    this.api.lister().subscribe({
      next: liste => this.utilisateurs.set(liste),
      error: (err: HttpErrorResponse) => this.erreur.set(UserApi.message(err))
    });
  }

  private afficherProfil(p: Profil): void {
    this.profil.set(p);
    this.formProfil.reset({ nom: p.nom ?? '', email: p.email ?? '', telephone: p.telephone ?? '' });
  }

  /* ---------------- Profil ---------------- */

  protected enregistrerProfil(): void {
    if (this.formProfil.invalid) {
      this.formProfil.markAllAsTouched();
      return;
    }
    const v = this.formProfil.getRawValue();
    this.envoyer(
      this.api.modifierProfil({ nom: v.nom.trim(), email: v.email.trim(), telephone: v.telephone.trim() || null }),
      'Profil enregistré',
      p => this.afficherProfil(p)
    );
  }

  /* ---------------- Villes favorites ---------------- */

  protected ajouterFavori(): void {
    if (this.formFavori.invalid) {
      return;
    }
    this.envoyer(this.api.ajouterFavori(this.formFavori.getRawValue().ville.trim()), 'Ville ajoutée', f => {
      this.favoris.update(liste => [...liste, f]);
      this.formFavori.reset();
    });
  }

  protected retirerFavori(f: VilleFavorite): void {
    this.envoyer(this.api.retirerFavori(f.ville), 'Ville retirée', () =>
      this.favoris.update(liste => liste.filter(x => x.id !== f.id))
    );
  }

  /* ---------------- Abonnements ---------------- */

  protected creerAbonnement(): void {
    if (this.formAbonnement.invalid) {
      return;
    }
    const v = this.formAbonnement.getRawValue();
    this.envoyer(this.api.creerAbonnement({ ...v, region: v.region.trim(), actif: true }), 'Abonnement créé', a => {
      this.abonnements.update(liste => [...liste, a]);
      this.formAbonnement.reset();
    });
  }

  protected modifierAbonnement(a: Abonnement, changement: Partial<AbonnementRequest>): void {
    const { region, niveauMin, canal, actif } = { ...a, ...changement };
    this.envoyer(
      this.api.modifierAbonnement(a.id, { region, niveauMin, canal, actif }),
      'Abonnement modifié',
      maj => this.abonnements.update(liste => liste.map(x => (x.id === maj.id ? maj : x)))
    );
  }

  protected supprimerAbonnement(a: Abonnement): void {
    this.envoyer(this.api.supprimerAbonnement(a.id), 'Abonnement supprimé', () =>
      this.abonnements.update(liste => liste.filter(x => x.id !== a.id))
    );
  }

  /* ---------------- Outils ---------------- */

  protected initiales(nom: string | null): string {
    return (nom ?? '?').split(' ').map(p => p.charAt(0)).join('').slice(0, 2).toUpperCase();
  }

  private envoyer<T>(requete: Observable<T>, message: string, appliquer: (resultat: T) => void): void {
    this.envoi.set(true);
    this.toast.set(null);
    this.erreur.set(null);
    requete.subscribe({
      next: resultat => {
        appliquer(resultat);
        this.envoi.set(false);
        this.notifier(message);
        this.chargerListe();
      },
      error: (err: HttpErrorResponse) => {
        this.envoi.set(false);
        this.erreur.set(UserApi.message(err));
      }
    });
  }

  private notifier(message: string): void {
    this.toast.set(message);
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => this.toast.set(null), 3000);
  }
}
