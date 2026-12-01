import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section class="settings-page">
      <header class="page-header">
        <h1>Settings</h1>
        <p>Account and platform preferences.</p>
      </header>

      <div class="settings-card">
        <h2>Account</h2>
        <p class="settings-value">{{ authService.currentUser()?.fullName || 'Athlete' }}</p>
        <p class="settings-value">{{ authService.currentUser()?.email }}</p>
        <div class="settings-actions">
          <a routerLink="/profile" class="settings-link">Edit profile</a>
          <button type="button" (click)="authService.logout()">Log out</button>
        </div>
      </div>

      <div class="settings-card">
        <h2>Security</h2>
        <p class="settings-value">Session authenticated with a JWT token.</p>
      </div>
    </section>
  `,
  styles: [`
    .settings-page { max-width: 760px; margin: 0 auto; padding: 1.5rem; }
    .page-header h1 { margin: 0 0 0.25rem; color: #fff; }
    .page-header p { margin: 0 0 1.5rem; color: var(--text-muted); }
    .settings-card { padding: 1.25rem; margin-bottom: 1rem; border-radius: var(--radius-md); border: 1px solid var(--border-color); background: var(--bg-card); }
    .settings-card h2 { margin: 0 0 0.75rem; color: #fff; font-size: 1rem; }
    .settings-value { margin: 0.25rem 0; color: var(--text-muted); }
    .settings-actions { display: flex; gap: 0.75rem; margin-top: 1rem; }
    .settings-link, button { padding: 0.5rem 0.9rem; border-radius: var(--radius-md); border: 1px solid var(--border-color); background: rgba(255,255,255,0.04); color: #fff; text-decoration: none; cursor: pointer; }
  `]
})
export class SettingsComponent {
  authService = inject(AuthService);
}
