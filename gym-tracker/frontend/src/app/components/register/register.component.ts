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
    <div class="auth-wrapper">
      <div class="auth-card">
        <div class="auth-header">
          <div class="auth-icon">
            <i class="fa-solid fa-user-plus"></i>
          </div>
          <h2>Create Your Gym Profile</h2>
          <p class="auth-subtitle">Set your stats, goals, and track your muscle evolution</p>
        </div>

        <div *ngIf="errorMessage()" class="alert-error">
          <i class="fa-solid fa-triangle-exclamation"></i>
          <span>{{ errorMessage() }}</span>
        </div>

        <form (ngSubmit)="onSubmit()" class="auth-form">
          <!-- Account Basics -->
          <div class="section-title">
            <i class="fa-solid fa-id-card"></i>
            <span>Account Details</span>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div class="form-group">
              <label class="form-label">Full Name</label>
              <input type="text" class="form-control" [(ngModel)]="form.fullName" name="fullName" placeholder="e.g. John Doe" required />
            </div>
            <div class="form-group">
              <label class="form-label">Email</label>
              <input type="email" class="form-control" [(ngModel)]="form.email" name="email" placeholder="john@example.com" required />
            </div>
          </div>

          <div class="form-group">
            <label class="form-label">Password</label>
            <input type="password" class="form-control" [(ngModel)]="form.password" name="password" placeholder="At least 6 characters" required />
          </div>

          <!-- Body Metrics -->
          <div class="section-title">
            <i class="fa-solid fa-weight-scale"></i>
            <span>Body Metrics & Physical Stats</span>
          </div>

          <div class="grid grid-cols-3 gap-3">
            <div class="form-group">
              <label class="form-label">Age</label>
              <input type="number" class="form-control" [(ngModel)]="form.age" name="age" placeholder="25" />
            </div>
            <div class="form-group">
              <label class="form-label">Gender</label>
              <select class="form-control" [(ngModel)]="form.gender" name="gender">
                <option value="MALE">Male</option>
                <option value="FEMALE">Female</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Height (cm)</label>
              <input type="number" class="form-control" [(ngModel)]="form.heightCm" name="heightCm" placeholder="180" />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div class="form-group">
              <label class="form-label">Current Weight (kg)</label>
              <input type="number" step="0.5" class="form-control" [(ngModel)]="form.weightKg" name="weightKg" placeholder="78.5" />
            </div>
            <div class="form-group">
              <label class="form-label">Target Weight (kg)</label>
              <input type="number" step="0.5" class="form-control" [(ngModel)]="form.targetWeightKg" name="targetWeightKg" placeholder="85.0" />
            </div>
          </div>

          <!-- Goals & Experience -->
          <div class="section-title">
            <i class="fa-solid fa-bullseye"></i>
            <span>Fitness Goal & Level</span>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div class="form-group">
              <label class="form-label">Primary Goal</label>
              <select class="form-control" [(ngModel)]="form.fitnessGoal" name="fitnessGoal">
                <option value="MUSCLE_GAIN">Muscle Hypertrophy</option>
                <option value="STRENGTH">Strength & Powerlifting</option>
                <option value="FAT_LOSS">Fat Loss & Conditioning</option>
                <option value="GENERAL_FITNESS">General Health & Tone</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Experience Level</label>
              <select class="form-control" [(ngModel)]="form.experienceLevel" name="experienceLevel">
                <option value="BEGINNER">Beginner (&lt; 1 yr)</option>
                <option value="INTERMEDIATE">Intermediate (1-3 yrs)</option>
                <option value="ADVANCED">Advanced (3+ yrs)</option>
              </select>
            </div>
          </div>

          <button type="submit" class="btn btn-primary btn-block" [disabled]="loading()">
            <span *ngIf="!loading()">Create Account & Start Training</span>
            <span *ngIf="loading()"><i class="fa-solid fa-spinner fa-spin"></i> Creating profile...</span>
          </button>
        </form>

        <div class="auth-footer">
          <p>Already have an account? <a routerLink="/login">Sign in</a></p>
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
      padding: 2.5rem 1rem;
      background: radial-gradient(circle at 50% 20%, rgba(16, 185, 129, 0.08) 0%, transparent 60%);
    }
    .auth-card {
      width: 100%;
      max-width: 580px;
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
    .section-title {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      font-family: var(--font-heading);
      font-size: 0.85rem;
      font-weight: 700;
      color: var(--primary);
      text-transform: uppercase;
      letter-spacing: 0.08em;
      margin: 1.25rem 0 0.75rem;
      padding-bottom: 0.35rem;
      border-bottom: 1px solid var(--border-color);
    }
    .btn-block {
      width: 100%;
      padding: 0.85rem;
      font-size: 1rem;
      margin-top: 1.5rem;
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
    .auth-footer {
      margin-top: 1.5rem;
      text-align: center;
      font-size: 0.875rem;
      color: var(--text-muted);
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
      this.errorMessage.set('Please fill in your name, email, and password.');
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
        this.errorMessage.set(err.error?.message || 'Registration failed. Email might already be taken.');
      }
    });
  }
}
