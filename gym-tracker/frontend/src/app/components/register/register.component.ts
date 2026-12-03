import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="auth-shell">
      <section class="auth-visual">
        <a routerLink="/login" class="brand">
          <span class="brand-mark"><i class="fa-solid fa-heart-pulse"></i></span>
          <span class="brand-copy">
            <span class="brand-title">Coach<span>Santé</span></span>
            <span class="brand-sub">HEALTH PLATFORM</span>
          </span>
        </a>

        <div class="visual-content">
          <p class="eyebrow">Rejoindre la plateforme</p>
          <h1>Construisez votre<br />progression.</h1>
          <p class="visual-text">
            Créez votre profil athlète pour recevoir un suivi personnalisé de vos entraînements,
            de votre nutrition et de votre santé.
          </p>
          <ul class="feature-list">
            <li><i class="fa-solid fa-user-check"></i> Profil athlète et objectifs personnalisés</li>
            <li><i class="fa-solid fa-wand-magic-sparkles"></i> Recommandations adaptées à votre niveau</li>
            <li><i class="fa-solid fa-chart-simple"></i> Suivi clair de votre évolution</li>
          </ul>
        </div>

        <div class="visual-orbs">
          <span class="orb orb-a"></span>
          <span class="orb orb-b"></span>
          <span class="orb orb-c"></span>
        </div>
      </section>

      <section class="auth-panel">
        <div class="auth-card">
          <div class="auth-header">
            <span class="auth-icon"><i class="fa-solid fa-user-plus"></i></span>
            <p class="eyebrow">Inscription</p>
            <h2>Créer mon profil</h2>
            <p class="auth-subtitle">Renseignez vos informations de départ.</p>
          </div>

          <div *ngIf="errorMessage()" class="alert-error" role="alert">
            <i class="fa-solid fa-triangle-exclamation" aria-hidden="true"></i>
            <span>{{ errorMessage() }}</span>
          </div>

          <form (ngSubmit)="onSubmit()" class="auth-form">
            <div class="section-title"><i class="fa-solid fa-id-card"></i><span>Compte</span></div>

            <div class="grid grid-cols-2 gap-3">
              <div class="form-group">
                <label class="form-label">Nom complet</label>
                <input type="text" class="form-control" [(ngModel)]="form.fullName" name="fullName" autocomplete="name" placeholder="Ex. John Doe" required />
              </div>
              <div class="form-group">
                <label class="form-label">E-mail</label>
                <input type="email" class="form-control" [(ngModel)]="form.email" name="email" autocomplete="email" placeholder="john@exemple.com" required />
              </div>
            </div>

            <div class="form-group">
              <label class="form-label">Mot de passe</label>
              <input type="password" class="form-control" [(ngModel)]="form.password" name="password" autocomplete="new-password" placeholder="6 caractères minimum" required />
            </div>

            <div class="section-title"><i class="fa-solid fa-weight-scale"></i><span>Mensurations</span></div>

            <div class="grid grid-cols-3 gap-3">
              <div class="form-group">
                <label class="form-label">Âge</label>
                <input type="number" class="form-control" [(ngModel)]="form.age" name="age" placeholder="25" />
              </div>
              <div class="form-group">
                <label class="form-label">Genre</label>
                <select class="form-control" [(ngModel)]="form.gender" name="gender" aria-label="Genre">
                  <option value="MALE">Homme</option>
                  <option value="FEMALE">Femme</option>
                  <option value="OTHER">Autre</option>
                </select>
              </div>
              <div class="form-group">
                <label class="form-label">Taille (cm)</label>
                <input type="number" class="form-control" [(ngModel)]="form.heightCm" name="heightCm" placeholder="180" />
              </div>
            </div>

            <div class="grid grid-cols-2 gap-3">
              <div class="form-group">
                <label class="form-label">Poids actuel (kg)</label>
                <input type="number" step="0.5" class="form-control" [(ngModel)]="form.weightKg" name="weightKg" placeholder="78.5" />
              </div>
              <div class="form-group">
                <label class="form-label">Poids cible (kg)</label>
                <input type="number" step="0.5" class="form-control" [(ngModel)]="form.targetWeightKg" name="targetWeightKg" placeholder="85.0" />
              </div>
            </div>

            <div class="section-title"><i class="fa-solid fa-bullseye"></i><span>Objectif</span></div>

            <div class="grid grid-cols-2 gap-3">
              <div class="form-group">
                <label class="form-label">Objectif principal</label>
                <select class="form-control" [(ngModel)]="form.fitnessGoal" name="fitnessGoal" aria-label="Objectif principal">
                  <option value="MUSCLE_GAIN">Hypertrophie musculaire</option>
                  <option value="STRENGTH">Force & powerlifting</option>
                  <option value="FAT_LOSS">Perte de gras & conditionnement</option>
                  <option value="GENERAL_FITNESS">Santé générale & tonus</option>
                </select>
              </div>
              <div class="form-group">
                <label class="form-label">Niveau</label>
                <select class="form-control" [(ngModel)]="form.experienceLevel" name="experienceLevel" aria-label="Niveau">
                  <option value="BEGINNER">Débutant (&lt; 1 an)</option>
                  <option value="INTERMEDIATE">Intermédiaire (1-3 ans)</option>
                  <option value="ADVANCED">Avancé (3+ ans)</option>
                </select>
              </div>
            </div>

            <button type="submit" class="btn btn-primary btn-block" [disabled]="loading()">
              <span *ngIf="!loading()">Créer mon compte</span>
              <span *ngIf="loading()"><i class="fa-solid fa-spinner fa-spin"></i> Création du profil…</span>
            </button>
          </form>

          <div class="auth-footer">
            <p>Déjà un compte ? <a routerLink="/login">Se connecter</a></p>
          </div>
        </div>
      </section>
    </div>
  `,
  styles: [`
    :host { display: block; }

    .auth-shell {
      min-height: 100vh;
      display: grid;
      grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr);
      background: var(--background);
    }

    .auth-visual {
      position: relative;
      overflow: hidden;
      padding: clamp(24px, 4vw, 56px);
      display: flex;
      flex-direction: column;
      gap: 48px;
      border-right: 1px solid var(--border-color);
      background:
        radial-gradient(700px 460px at 86% 8%, rgba(139, 92, 246, 0.18), transparent 60%),
        radial-gradient(600px 400px at 8% 92%, rgba(56, 189, 248, 0.16), transparent 60%),
        linear-gradient(160deg, #0d1a2c 0%, #0a1322 100%);
    }

    .auth-panel {
      display: flex;
      align-items: center;
      justify-content: center;
      min-width: 0;
      padding: clamp(24px, 4vw, 48px);
      background: radial-gradient(600px 400px at 70% 0%, rgba(139, 92, 246, 0.05), transparent 60%);
    }

    .auth-card {
      width: 100%;
      min-width: 0;
      max-width: 600px;
      background: var(--surface);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-xl);
      padding: clamp(24px, 3vw, 40px);
      box-shadow: var(--shadow-lg);
    }

    .brand { display: inline-flex; align-items: center; gap: 0.7rem; text-decoration: none; z-index: 2; }
    .brand-mark {
      width: 44px; height: 44px; border-radius: 13px; display: grid; place-items: center;
      color: #04121d; font-size: 1.25rem;
      background: linear-gradient(140deg, #7dd3fc 0%, var(--primary) 45%, var(--secondary) 140%);
      box-shadow: 0 10px 26px -10px rgba(56, 189, 248, 0.85);
    }
    .brand-copy { display: flex; flex-direction: column; line-height: 1.05; }
    .brand-title { font-family: var(--font-heading); font-size: 1.25rem; font-weight: 800; letter-spacing: -0.03em; color: var(--text-primary); }
    .brand-title span { color: var(--primary); }
    .brand-sub { font-size: 0.56rem; letter-spacing: 0.18em; font-weight: 700; color: var(--text-muted); margin-top: 3px; }

    .visual-content { position: relative; z-index: 2; margin: auto 0; max-width: 520px; }
    .visual-content h1 { font-size: clamp(2.1rem, 3.2vw, 3.2rem); font-weight: 800; letter-spacing: -0.04em; margin: 0.6rem 0 1rem; }
    .visual-text { color: var(--text-secondary); font-size: 1rem; max-width: 44ch; }
    .feature-list { list-style: none; margin-top: 2rem; display: flex; flex-direction: column; gap: 0.8rem; }
    .feature-list li { display: flex; align-items: center; gap: 0.75rem; color: var(--text-secondary); font-size: 0.9rem; }
    .feature-list i {
      width: 32px; height: 32px; border-radius: 9px; display: grid; place-items: center;
      background: rgba(139, 92, 246, 0.14); color: #c4b5fd; border: 1px solid rgba(139, 92, 246, 0.24);
    }
    .visual-orbs { position: absolute; inset: 0; pointer-events: none; }
    .orb { position: absolute; border-radius: 50%; filter: blur(60px); opacity: 0.5; }
    .orb-a { width: 260px; height: 260px; background: rgba(139, 92, 246, 0.35); top: -60px; right: -40px; }
    .orb-b { width: 220px; height: 220px; background: rgba(56, 189, 248, 0.3); bottom: 40px; left: -60px; }
    .orb-c { width: 160px; height: 160px; background: rgba(34, 197, 94, 0.2); bottom: 200px; right: 80px; }

    .auth-header { text-align: left; margin-bottom: 1.5rem; }
    .auth-icon {
      width: 52px; height: 52px; margin-bottom: 1rem; border-radius: 15px;
      background: linear-gradient(135deg, var(--secondary) 0%, var(--primary) 120%);
      display: grid; place-items: center; font-size: 1.4rem; color: #fff;
      box-shadow: 0 10px 26px -12px rgba(139, 92, 246, 0.8);
    }
    .auth-header h2 { font-size: 1.8rem; letter-spacing: -0.03em; margin: 0.2rem 0 0.35rem; }
    .auth-subtitle { color: var(--text-secondary); font-size: 0.9rem; }

    .section-title {
      display: flex; align-items: center; gap: 0.5rem;
      font-size: 0.72rem; font-weight: 700; color: var(--primary);
      text-transform: uppercase; letter-spacing: 0.1em;
      margin: 1.25rem 0 0.75rem; padding-bottom: 0.4rem;
      border-bottom: 1px solid var(--border-color);
    }

    .btn-block { width: 100%; min-height: 46px; margin-top: 1.5rem; }
    .alert-error { margin-bottom: 1.25rem; }
    .auth-footer { margin-top: 1.4rem; text-align: center; font-size: 0.85rem; color: var(--text-muted); }
    .auth-footer a { color: var(--primary); text-decoration: underline; text-underline-offset: 2px; }

    @media (max-width: 900px) {
      .auth-shell { grid-template-columns: minmax(0, 1fr); }
      .auth-visual { display: none; }
      .auth-panel { min-height: 100vh; }
    }

    @media (max-width: 560px) {
      .auth-panel { padding: 16px; }
      .auth-card .grid { grid-template-columns: 1fr !important; }
    }
  `]
})
export class RegisterComponent {
  private authService = inject(AuthService);
  private router = inject(Router);

  form = {
    fullName: '',
    email: '',
    password: '',
    age: 25,
    gender: 'MALE',
    heightCm: 178,
    weightKg: 75.0,
    targetWeightKg: 80.0,
    fitnessGoal: 'MUSCLE_GAIN',
    experienceLevel: 'INTERMEDIATE'
  };

  loading = signal(false);
  errorMessage = signal<string | null>(null);

  onSubmit(): void {
    if (!this.form.fullName || !this.form.email || !this.form.password) {
      this.errorMessage.set('Veuillez renseigner votre nom, e-mail et mot de passe.');
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService.register(this.form).subscribe({
      next: () => {
        this.loading.set(false);
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err.error?.message || 'Inscription impossible. Cet e-mail est peut-être déjà utilisé.');
      }
    });
  }
}
