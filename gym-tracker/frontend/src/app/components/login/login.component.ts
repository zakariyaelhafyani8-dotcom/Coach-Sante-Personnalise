import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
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
          <p class="eyebrow">Modern Tech Fitness</p>
          <h1>Votre santé,<br />pilotée par la donnée.</h1>
          <p class="visual-text">
            Suivez vos entraînements, votre nutrition et votre progression corporelle dans une
            plateforme unique, claire et intelligente.
          </p>
          <ul class="feature-list">
            <li><i class="fa-solid fa-chart-line"></i> Tableau de bord santé unifié</li>
            <li><i class="fa-solid fa-dumbbell"></i> Suivi des séances et de la surcharge progressive</li>
            <li><i class="fa-solid fa-utensils"></i> Journal alimentaire et objectifs nutritionnels</li>
            <li><i class="fa-solid fa-robot"></i> Recommandations assistées par IA</li>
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
            <span class="auth-icon"><i class="fa-solid fa-dumbbell"></i></span>
            <p class="eyebrow">Connexion</p>
            <h2>Bon retour</h2>
            <p class="auth-subtitle">Connectez-vous pour suivre votre progression.</p>
          </div>

          <div *ngIf="errorMessage()" class="alert-error" role="alert">
            <i class="fa-solid fa-triangle-exclamation" aria-hidden="true"></i>
            <span>{{ errorMessage() }}</span>
          </div>

          <form (ngSubmit)="onSubmit()" class="auth-form">
            <div class="form-group">
              <label class="form-label" for="login-email">Adresse e-mail</label>
              <div class="input-with-icon">
                <i class="fa-solid fa-envelope input-icon" aria-hidden="true"></i>
                <input
                  id="login-email"
                  type="email"
                  class="form-control with-icon"
                  [(ngModel)]="email"
                  name="email"
                  autocomplete="email"
                  placeholder="nom@exemple.com"
                  required
                />
              </div>
            </div>

            <div class="form-group">
              <label class="form-label" for="login-password">Mot de passe</label>
              <div class="input-with-icon">
                <i class="fa-solid fa-lock input-icon" aria-hidden="true"></i>
                <input
                  id="login-password"
                  type="password"
                  class="form-control with-icon"
                  [(ngModel)]="password"
                  name="password"
                  autocomplete="current-password"
                  placeholder="••••••••"
                  required
                />
              </div>
            </div>

            <button type="submit" class="btn btn-primary btn-block" [disabled]="loading()">
              <span *ngIf="!loading()">Se connecter</span>
              <span *ngIf="loading()"><i class="fa-solid fa-spinner fa-spin"></i> Authentification…</span>
            </button>
          </form>

          <div class="demo-box">
            <div class="demo-divider"><span>OU DÉMARRAGE RAPIDE</span></div>
            <button type="button" class="btn btn-secondary btn-block demo-btn" (click)="loginAsDemo()" [disabled]="loading()">
              <i class="fa-solid fa-bolt highlight-icon"></i>
              <span>Démo instantanée (Alex, 4 semaines)</span>
            </button>
          </div>

          <div class="auth-footer">
            <p>Pas encore de compte ? <a routerLink="/register">Créer un compte</a></p>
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
        radial-gradient(700px 460px at 86% 8%, rgba(56, 189, 248, 0.18), transparent 60%),
        radial-gradient(600px 400px at 8% 92%, rgba(139, 92, 246, 0.16), transparent 60%),
        linear-gradient(160deg, #0d1a2c 0%, #0a1322 100%);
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

    .visual-content { position: relative; z-index: 2; margin-top: auto; margin-bottom: auto; max-width: 520px; }
    .visual-content h1 { font-size: clamp(2.2rem, 3.4vw, 3.4rem); font-weight: 800; letter-spacing: -0.04em; margin: 0.6rem 0 1rem; }
    .visual-text { color: var(--text-secondary); font-size: 1rem; max-width: 44ch; }

    .feature-list { list-style: none; margin-top: 2rem; display: flex; flex-direction: column; gap: 0.8rem; }
    .feature-list li { display: flex; align-items: center; gap: 0.75rem; color: var(--text-secondary); font-size: 0.9rem; }
    .feature-list i {
      width: 32px; height: 32px; border-radius: 9px; display: grid; place-items: center;
      background: rgba(56, 189, 248, 0.12); color: var(--primary); border: 1px solid rgba(56, 189, 248, 0.22);
    }

    .visual-orbs { position: absolute; inset: 0; pointer-events: none; }
    .orb { position: absolute; border-radius: 50%; filter: blur(60px); opacity: 0.5; }
    .orb-a { width: 260px; height: 260px; background: rgba(56, 189, 248, 0.35); top: -60px; right: -40px; }
    .orb-b { width: 220px; height: 220px; background: rgba(139, 92, 246, 0.3); bottom: 40px; left: -60px; }
    .orb-c { width: 160px; height: 160px; background: rgba(34, 197, 94, 0.22); bottom: 200px; right: 80px; }

    .auth-panel {
      display: flex; align-items: center; justify-content: center;
      min-width: 0;
      padding: clamp(24px, 4vw, 48px);
      background: radial-gradient(600px 400px at 70% 0%, rgba(56, 189, 248, 0.06), transparent 60%);
    }

    .auth-card {
      width: 100%;
      min-width: 0;
      max-width: 430px;
      background: var(--surface);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-xl);
      padding: clamp(24px, 3vw, 40px);
      box-shadow: var(--shadow-lg);
    }

    .auth-header { text-align: left; margin-bottom: 1.75rem; }
    .auth-icon {
      width: 52px; height: 52px; margin-bottom: 1rem; border-radius: 15px;
      background: linear-gradient(135deg, var(--primary) 0%, var(--primary-hover) 100%);
      display: grid; place-items: center; font-size: 1.45rem; color: #04121d;
      box-shadow: 0 10px 26px -12px rgba(56, 189, 248, 0.8);
    }
    .auth-header h2 { font-size: 1.8rem; letter-spacing: -0.03em; margin: 0.2rem 0 0.35rem; }
    .auth-subtitle { color: var(--text-secondary); font-size: 0.9rem; }

    .input-with-icon { position: relative; }
    .input-icon { position: absolute; left: 1rem; top: 50%; transform: translateY(-50%); color: var(--text-muted); font-size: 0.9rem; pointer-events: none; }
    .form-control.with-icon { padding-left: 2.7rem; }

    .btn-block { width: 100%; min-height: 46px; }

    .alert-error { margin-bottom: 1.25rem; }

    .demo-box { margin-top: 1.6rem; }
    .demo-divider { position: relative; text-align: center; margin-bottom: 1.1rem; }
    .demo-divider::before { content: ''; position: absolute; top: 50%; left: 0; right: 0; height: 1px; background: var(--border-color); }
    .demo-divider span {
      position: relative; background: var(--surface); padding: 0 0.75rem;
      font-size: 0.66rem; font-weight: 700; color: var(--text-muted); letter-spacing: 0.12em;
    }
    .demo-btn { white-space: normal; text-align: center; border: 1px dashed rgba(56, 189, 248, 0.4); background: rgba(56, 189, 248, 0.05); color: #7dd3fc; }
    .demo-btn:hover { background: rgba(56, 189, 248, 0.12); border-color: var(--primary); }
    .highlight-icon { color: var(--warning); }

    .auth-footer { margin-top: 1.5rem; text-align: center; font-size: 0.85rem; color: var(--text-muted); }
    .auth-footer a { color: var(--primary); text-decoration: underline; text-underline-offset: 2px; }

    @media (max-width: 900px) {
      .auth-shell { grid-template-columns: minmax(0, 1fr); }
      .auth-visual { display: none; }
      .auth-panel { min-height: 100vh; }
    }
    @media (max-width: 560px) {
      .auth-panel { padding: 16px; }
    }
  `]
})
export class LoginComponent {
  private authService = inject(AuthService);
  private router = inject(Router);

  email = '';
  password = '';
  loading = signal(false);
  errorMessage = signal<string | null>(null);

  onSubmit(): void {
    if (!this.email || !this.password) {
      this.errorMessage.set('Veuillez renseigner votre e-mail et votre mot de passe.');
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService.login({ email: this.email, password: this.password }).subscribe({
      next: () => {
        this.loading.set(false);
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(err.error?.message || 'E-mail ou mot de passe invalide.');
      }
    });
  }

  loginAsDemo(): void {
    this.email = 'alex@fitness.com';
    this.password = 'password123';
    this.onSubmit();
  }
}
