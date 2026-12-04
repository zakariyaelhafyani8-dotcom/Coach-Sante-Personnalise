import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="container settings-page">
      <header class="header-section">
        <div>
          <span class="eyebrow">Account</span>
          <h1 class="page-title">Settings</h1>
          <p class="page-subtitle">Manage your account and view security information.</p>
        </div>
      </header>

      <div class="settings-grid">
        <section class="card account-card">
          <div class="card-head">
            <span class="card-icon"><i class="fa-solid fa-user"></i></span>
            <div>
              <h2>Account</h2>
              <p>Your athlete profile information.</p>
            </div>
          </div>
          <div class="info-rows">
            <div class="info-row"><span>Full name</span><strong>{{ authService.currentUser()?.fullName || 'Athlete' }}</strong></div>
            <div class="info-row"><span>Email address</span><strong>{{ authService.currentUser()?.email || '—' }}</strong></div>
          </div>
          <a routerLink="/profile" class="btn btn-primary"><i class="fa-solid fa-user-pen"></i> Edit profile</a>
        </section>

        <section class="card security-card">
          <div class="card-head">
            <span class="card-icon violet"><i class="fa-solid fa-shield-halved"></i></span>
            <div>
              <h2>Security</h2>
              <p>Authentication and session.</p>
            </div>
          </div>
          <div class="security-status">
            <span class="status-dot"></span>
            <div>
              <strong>Active session</strong>
              <p>Your session is authenticated with a JWT token.</p>
            </div>
          </div>
          <div class="info-rows">
            <div class="info-row"><span>Method</span><strong>JWT stateless</strong></div>
            <div class="info-row"><span>Storage</span><strong>Local browser</strong></div>
          </div>
          <button type="button" class="btn btn-danger" (click)="authService.logout()">
            <i class="fa-solid fa-arrow-right-from-bracket"></i> Sign out
          </button>
        </section>
      </div>
    </div>
  `,
  styles: [`
    .settings-page { max-width: 1000px; display: flex; flex-direction: column; gap: 1.25rem; }
    .settings-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 1.25rem; }
    .account-card, .security-card { display: flex; flex-direction: column; gap: 1rem; height: 100%; }
    .card-head { display: flex; gap: 0.85rem; align-items: flex-start; }
    .card-icon {
      width: 42px; height: 42px; flex-shrink: 0; border-radius: 12px; display: grid; place-items: center;
      background: var(--primary-soft); color: var(--primary); border: 1px solid rgba(56, 189, 248, 0.25);
    }
    .card-icon.violet { background: var(--secondary-soft); color: #c4b5fd; border-color: rgba(139, 92, 246, 0.3); }
    .card-head h2 { font-size: var(--fs-h3); }
    .card-head p { font-size: var(--fs-xs); color: var(--text-muted); }
    .info-rows { display: flex; flex-direction: column; border: 1px solid var(--border-color); border-radius: var(--radius-md); overflow: hidden; }
    .info-row { display: flex; justify-content: space-between; gap: 1rem; padding: 0.7rem 0.9rem; font-size: var(--fs-sm); }
    .info-row + .info-row { border-top: 1px solid var(--border-color); }
    .info-row span { color: var(--text-muted); }
    .info-row strong { color: var(--text-primary); font-weight: 600; word-break: break-word; text-align: right; }
    .security-status { display: flex; gap: 0.75rem; align-items: flex-start; padding: 0.85rem; border-radius: var(--radius-md); background: var(--success-soft); border: 1px solid rgba(34, 197, 94, 0.25); }
    .security-status strong { color: #86efac; }
    .security-status p { color: var(--text-secondary); font-size: var(--fs-xs); margin-top: 0.15rem; }
    .status-dot { width: 9px; height: 9px; border-radius: 50%; background: var(--success); margin-top: 0.35rem; box-shadow: 0 0 0 4px rgba(34, 197, 94, 0.15); flex-shrink: 0; }
    .account-card .btn, .security-card .btn { align-self: flex-start; }
  `]
})
export class SettingsComponent {
  authService = inject(AuthService);
}
