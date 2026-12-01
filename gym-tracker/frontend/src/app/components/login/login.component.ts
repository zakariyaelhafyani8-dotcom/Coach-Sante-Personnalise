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
    <div class="auth-wrapper">
      <div class="auth-card">
        <div class="auth-header">
          <div class="auth-icon">
            <i class="fa-solid fa-dumbbell"></i>
          </div>
          <h2>Welcome Back</h2>
          <p class="auth-subtitle">Log in to track your gym progress and muscle growth</p>
        </div>

        <div *ngIf="errorMessage()" class="alert-error">
          <i class="fa-solid fa-triangle-exclamation"></i>
          <span>{{ errorMessage() }}</span>
        </div>

        <form (ngSubmit)="onSubmit()" class="auth-form">
          <div class="form-group">
            <label class="form-label">Email Address</label>
            <div class="input-with-icon">
              <i class="fa-solid fa-envelope input-icon"></i>
              <input
                type="email"
                class="form-control with-icon"
                [(ngModel)]="email"
                name="email"
                placeholder="name@example.com"
                required
              />
            </div>
          </div>

          <div class="form-group">
            <label class="form-label">Password</label>
            <div class="input-with-icon">
              <i class="fa-solid fa-lock input-icon"></i>
              <input
                type="password"
                class="form-control with-icon"
                [(ngModel)]="password"
                name="password"
                placeholder="••••••••"
                required
              />
            </div>
          </div>

          <button type="submit" class="btn btn-primary btn-block" [disabled]="loading()">
            <span *ngIf="!loading()">Sign In to Dashboard</span>
            <span *ngIf="loading()"><i class="fa-solid fa-spinner fa-spin"></i> Authenticating...</span>
          </button>
        </form>

        <!-- Quick Demo Login Button -->
        <div class="demo-box">
          <div class="demo-divider">
            <span>OR QUICK START</span>
          </div>
          <button type="button" class="btn btn-secondary btn-block demo-btn" (click)="loginAsDemo()" [disabled]="loading()">
            <i class="fa-solid fa-bolt highlight-icon"></i>
            <span>Instant Demo (Alex with 4 Weeks Progress)</span>
          </button>
        </div>

        <div class="auth-footer">
          <p>Don't have an account? <a routerLink="/register">Register here</a></p>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .auth-wrapper {
      min-height: calc(100vh - 70px);
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 2rem 1rem;
      background: radial-gradient(circle at 50% 20%, rgba(16, 185, 129, 0.08) 0%, transparent 60%);
    }
    .auth-card {
      width: 100%;
      max-width: 440px;
      background: var(--bg-card);
      border: 1px solid rgba(255, 255, 255, 0.1);
      border-radius: var(--radius-xl);
      padding: 2.5rem 2rem;
      box-shadow: 0 20px 40px rgba(0, 0, 0, 0.6);
    }
    .auth-header {
      text-align: center;
      margin-bottom: 2rem;
    }
    .auth-icon {
      width: 56px;
      height: 56px;
      margin: 0 auto 1rem;
      border-radius: 16px;
      background: linear-gradient(135deg, #10b981 0%, #059669 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 1.75rem;
      color: #fff;
      box-shadow: 0 8px 20px rgba(16, 185, 129, 0.35);
    }
    .auth-header h2 {
      font-size: 1.75rem;
      color: #fff;
      margin-bottom: 0.5rem;
    }
    .auth-subtitle {
      color: var(--text-muted);
      font-size: 0.9rem;
    }
    .input-with-icon {
      position: relative;
    }
    .input-icon {
      position: absolute;
      left: 1rem;
      top: 50%;
      transform: translateY(-50%);
      color: var(--text-dim);
      font-size: 0.95rem;
    }
    .form-control.with-icon {
      padding-left: 2.75rem;
    }
    .btn-block {
      width: 100%;
      padding: 0.85rem;
      font-size: 1rem;
    }
    .alert-error {
      background: rgba(239, 68, 68, 0.15);
      border: 1px solid rgba(239, 68, 68, 0.3);
      color: #f87171;
      padding: 0.75rem 1rem;
      border-radius: var(--radius-md);
      margin-bottom: 1.5rem;
      font-size: 0.875rem;
      display: flex;
      align-items: center;
      gap: 0.5rem;
    }
    .demo-box {
      margin-top: 1.75rem;
    }
    .demo-divider {
      position: relative;
      text-align: center;
      margin-bottom: 1.25rem;
    }
    .demo-divider::before {
      content: '';
      position: absolute;
      top: 50%;
      left: 0;
      right: 0;
      height: 1px;
      background: var(--border-color);
    }
    .demo-divider span {
      position: relative;
      background: var(--bg-card);
      padding: 0 0.75rem;
      font-size: 0.75rem;
      font-weight: 700;
      color: var(--text-dim);
      letter-spacing: 0.1em;
    }
    .demo-btn {
      border: 1px dashed rgba(16, 185, 129, 0.4);
      background: rgba(16, 185, 129, 0.05);
      color: #34d399;
    }
    .demo-btn:hover {
      background: rgba(16, 185, 129, 0.12);
      border-color: #10b981;
    }
    .highlight-icon {
      color: #fbbf24;
    }
    .auth-footer {
      margin-top: 1.75rem;
      text-align: center;
      font-size: 0.875rem;
      color: var(--text-muted);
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
      this.errorMessage.set('Please provide both email and password.');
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
        this.errorMessage.set(err.error?.message || 'Invalid email or password.');
      }
    });
  }

  loginAsDemo(): void {
    this.email = 'alex@fitness.com';
    this.password = 'password123';
    this.onSubmit();
  }
}
