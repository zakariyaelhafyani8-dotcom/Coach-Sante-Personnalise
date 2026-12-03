import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProfileService } from '../../services/profile.service';
import { UserProfile } from '../../models/gym.models';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Athlete Profile & Physical Infos</h1>
          <p class="page-subtitle">Manage your personal measurements, body stats, and fitness objectives</p>
        </div>
      </div>

      <div class="grid grid-cols-3 gap-6 profile-grid">
        <!-- Left Side: Profile Summary & Health Metrics (1 col) -->
        <div class="flex-col gap-4">
          <div class="card athlete-badge-card">
            <div class="avatar-large">
              {{ getInitials() }}
            </div>
            <h3 class="athlete-name">{{ profile()?.fullName }}</h3>
            <p class="athlete-email">{{ profile()?.email }}</p>
            <span class="badge badge-LEGS" style="margin-top: 0.5rem;">
              {{ formatGoal(profile()?.fitnessGoal) }}
            </span>

            <div class="quick-stats-row">
              <div class="q-stat">
                <span class="q-val">{{ profile()?.totalWorkouts ?? '—' }}</span>
                <span class="q-lbl">Workouts</span>
              </div>
              <div class="q-stat">
                <span class="q-val">{{ profile()?.weightKg || '--' }} <small>kg</small></span>
                <span class="q-lbl">Current Weight</span>
              </div>
              <div class="q-stat">
                <span class="q-val">{{ profile()?.targetWeightKg || '--' }} <small>kg</small></span>
                <span class="q-lbl">Target Weight</span>
              </div>
            </div>
          </div>

          <!-- BMI & Nutrition Estimate Card -->
          <div class="card metric-box-card" *ngIf="profile()?.bmi">
            <h4><i class="fa-solid fa-heart-pulse text-primary"></i> Body Composition</h4>
            <div class="bmi-display">
              <div class="bmi-number">
                <span class="val">{{ profile()?.bmi }}</span>
                <span class="unit">BMI</span>
              </div>
              <div class="bmi-badge-wrap">
                <span class="badge" [ngClass]="getBmiBadgeClass()">{{ profile()?.bmiCategory }}</span>
                <span class="bmi-tip">{{ getBmiTip() }}</span>
              </div>
            </div>

            <!-- Protein & Macro recommendation -->
            <div class="macro-recs">
              <div class="macro-item">
                <span class="m-title"><i class="fa-solid fa-drumstick-bite text-orange"></i> Target Daily Protein:</span>
                <span class="m-value">{{ getProteinTarget() }} g / day</span>
              </div>
              <div class="macro-item">
                <span class="m-title"><i class="fa-solid fa-fire text-amber"></i> Est. Maintenance Calories:</span>
                <span class="m-value">{{ getCalorieEstimate() }} kcal / day</span>
              </div>
            </div>
          </div>
        </div>

        <!-- Right Side: Edit Infos Form (2 cols) -->
        <div class="card edit-profile-card col-span-2">
          <div class="card-header-clean">
            <h3><i class="fa-solid fa-user-pen text-primary"></i> Update Your Physical Infos</h3>
            <span *ngIf="successMessage()" class="alert-success-badge">
              <i class="fa-solid fa-check"></i> {{ successMessage() }}
            </span>
          </div>

          <form (ngSubmit)="onSubmit()" class="form-content">
            <div class="section-divider">
              <span>Personal Details</span>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div class="form-group">
                <label class="form-label">Full Name</label>
                <input type="text" class="form-control" [(ngModel)]="editForm.fullName" name="fullName" aria-label="Full Name" required />
              </div>
              <div class="form-group">
                <label class="form-label">Age (Years)</label>
                <input type="number" class="form-control" [(ngModel)]="editForm.age" name="age" aria-label="Age (Years)" />
              </div>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div class="form-group">
                <label class="form-label">Gender</label>
                <select class="form-control" [(ngModel)]="editForm.gender" name="gender" aria-label="Gender">
                  <option value="MALE">Male</option>
                  <option value="FEMALE">Female</option>
                  <option value="OTHER">Other</option>
                </select>
              </div>
              <div class="form-group">
                <label class="form-label">Height (cm)</label>
                <input type="number" class="form-control" [(ngModel)]="editForm.heightCm" name="heightCm" aria-label="Height (cm)" />
              </div>
            </div>

            <div class="section-divider">
              <span>Gym & Weight Targets</span>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div class="form-group">
                <label class="form-label">Current Weight (kg)</label>
                <input type="number" step="0.5" class="form-control" [(ngModel)]="editForm.weightKg" name="weightKg" aria-label="Current Weight (kg)" />
              </div>
              <div class="form-group">
                <label class="form-label">Target Weight (kg)</label>
                <input type="number" step="0.5" class="form-control" [(ngModel)]="editForm.targetWeightKg" name="targetWeightKg" aria-label="Target Weight (kg)" />
              </div>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div class="form-group">
                <label class="form-label">Primary Fitness Goal</label>
                <select class="form-control" [(ngModel)]="editForm.fitnessGoal" name="fitnessGoal" aria-label="Primary Fitness Goal">
                  <option value="MUSCLE_GAIN">Muscle Hypertrophy</option>
                  <option value="STRENGTH">Strength & Powerlifting</option>
                  <option value="FAT_LOSS">Fat Loss & Leaning</option>
                  <option value="GENERAL_FITNESS">General Health & Conditioning</option>
                </select>
              </div>
              <div class="form-group">
                <label class="form-label">Experience Level</label>
                <select class="form-control" [(ngModel)]="editForm.experienceLevel" name="experienceLevel" aria-label="Experience Level">
                  <option value="BEGINNER">Beginner (&lt; 1 year)</option>
                  <option value="INTERMEDIATE">Intermediate (1-3 years)</option>
                  <option value="ADVANCED">Advanced (3+ years)</option>
                </select>
              </div>
            </div>

            <div class="flex justify-end" style="margin-top: 1.5rem;">
              <button type="submit" class="btn btn-primary" [disabled]="saving()">
                <span *ngIf="!saving()"><i class="fa-solid fa-floppy-disk"></i> Save Profile Changes</span>
                <span *ngIf="saving()"><i class="fa-solid fa-spinner fa-spin"></i> Saving...</span>
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .header-section {
      margin-bottom: 2rem;
    }
    .page-title {
      font-size: 2rem;
      color: #fff;
    }
    .page-subtitle {
      color: var(--text-muted);
      font-size: 0.95rem;
    }
    .profile-grid {
      display: grid;
      grid-template-columns: 340px 1fr;
      gap: 1.5rem;
    }
    .athlete-badge-card {
      display: flex;
      flex-direction: column;
      align-items: center;
      text-align: center;
      padding: 2rem 1.5rem;
    }
    .avatar-large {
      width: 80px;
      height: 80px;
      border-radius: 50%;
      background: linear-gradient(135deg, #38bdf8 0%, #8b5cf6 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      font-size: 1.75rem;
      font-weight: 800;
      margin-bottom: 1rem;
      box-shadow: 0 8px 24px rgba(56, 189, 248, 0.35);
    }
    .athlete-name {
      font-size: 1.35rem;
      color: #fff;
    }
    .athlete-email {
      font-size: 0.85rem;
      color: var(--text-dim);
    }
    .quick-stats-row {
      display: flex;
      justify-content: space-around;
      width: 100%;
      border-top: 1px solid var(--border-color);
      margin-top: 1.5rem;
      padding-top: 1.25rem;
    }
    .q-stat {
      display: flex;
      flex-direction: column;
      align-items: center;
    }
    .q-val {
      font-family: var(--font-heading);
      font-size: 1.25rem;
      font-weight: 800;
      color: #fff;
    }
    .q-val small {
      font-size: 0.75rem;
      color: var(--text-muted);
    }
    .q-lbl {
      font-size: 0.7rem;
      color: var(--text-dim);
      text-transform: uppercase;
      margin-top: 0.2rem;
    }
    .metric-box-card {
      margin-top: 1.5rem;
      padding: 1.5rem;
    }
    .metric-box-card h4 {
      font-size: 1rem;
      color: #fff;
      margin-bottom: 1rem;
      display: flex;
      align-items: center;
      gap: 0.5rem;
    }
    .bmi-display {
      display: flex;
      align-items: center;
      gap: 1.25rem;
      background: rgba(255, 255, 255, 0.02);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      padding: 1rem;
      margin-bottom: 1rem;
    }
    .bmi-number {
      display: flex;
      flex-direction: column;
      align-items: center;
      background: rgba(56, 189, 248, 0.1);
      padding: 0.5rem 0.9rem;
      border-radius: var(--radius-sm);
    }
    .bmi-number .val {
      font-family: var(--font-heading);
      font-size: 1.5rem;
      font-weight: 800;
      color: #38bdf8;
    }
    .bmi-number .unit {
      font-size: 0.7rem;
      font-weight: 700;
      color: var(--text-dim);
    }
    .bmi-badge-wrap {
      display: flex;
      flex-direction: column;
      gap: 0.3rem;
    }
    .bmi-tip {
      font-size: 0.75rem;
      color: var(--text-dim);
    }
    .macro-recs {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
      border-top: 1px solid var(--border-color);
      padding-top: 1rem;
    }
    .macro-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 0.85rem;
    }
    .m-title {
      color: var(--text-muted);
      display: flex;
      align-items: center;
      gap: 0.4rem;
    }
    .m-value {
      font-weight: 700;
      color: #fff;
    }
    .edit-profile-card {
      padding: 2rem;
    }
    .card-header-clean {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 1.5rem;
    }
    .card-header-clean h3 {
      font-size: 1.25rem;
      color: #fff;
      display: flex;
      align-items: center;
      gap: 0.6rem;
    }
    .alert-success-badge {
      background: rgba(56, 189, 248, 0.15);
      border: 1px solid rgba(56, 189, 248, 0.3);
      color: #38bdf8;
      padding: 0.35rem 0.75rem;
      border-radius: var(--radius-sm);
      font-size: 0.8rem;
      font-weight: 600;
    }
    .section-divider {
      position: relative;
      margin: 1.5rem 0 1rem;
    }
    .section-divider::before {
      content: '';
      position: absolute;
      top: 50%;
      left: 0;
      right: 0;
      height: 1px;
      background: var(--border-color);
    }
    .section-divider span {
      position: relative;
      background: var(--bg-card);
      padding-right: 0.75rem;
      font-size: 0.8rem;
      font-weight: 700;
      color: var(--primary);
      text-transform: uppercase;
      letter-spacing: 0.05em;
    }
    .text-orange { color: #f97316; }
    .text-amber { color: #f59e0b; }
    @media (max-width: 900px) {
      .profile-grid {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class ProfileComponent implements OnInit {
  private profileService = inject(ProfileService);

  profile = signal<UserProfile | null>(null);
  saving = signal(false);
  successMessage = signal<string | null>(null);

  editForm: Partial<UserProfile> = {};

  ngOnInit(): void {
    this.loadProfile();
  }

  loadProfile(): void {
    this.profileService.getProfile().subscribe({
      next: (data) => {
        this.profile.set(data);
        this.editForm = { ...data };
      },
      error: (err) => console.error('Failed to load profile', err)
    });
  }

  onSubmit(): void {
    this.saving.set(true);
    this.successMessage.set(null);

    this.profileService.updateProfile(this.editForm).subscribe({
      next: (updated) => {
        this.profile.set(updated);
        this.editForm = { ...updated };
        this.saving.set(false);
        this.successMessage.set('Profile successfully updated!');
        setTimeout(() => this.successMessage.set(null), 3000);
      },
      error: (err) => {
        console.error('Failed to update profile', err);
        this.saving.set(false);
      }
    });
  }

  getInitials(): string {
    const name = this.profile()?.fullName;
    if (!name) return 'U';
    return name.split(' ').map(p => p[0]).join('').toUpperCase().substring(0, 2);
  }

  formatGoal(goal?: string): string {
    switch (goal) {
      case 'MUSCLE_GAIN': return 'Hypertrophy / Muscle Gain';
      case 'STRENGTH': return 'Strength & Powerlifting';
      case 'FAT_LOSS': return 'Fat Loss';
      case 'GENERAL_FITNESS': return 'General Fitness';
      default: return goal || 'Fitness';
    }
  }

  getBmiBadgeClass(): string {
    const cat = this.profile()?.bmiCategory;
    if (cat === 'Normal weight') return 'badge-LEGS';
    if (cat === 'Overweight') return 'badge-SHOULDERS';
    return 'badge-CHEST';
  }

  getBmiTip(): string {
    const cat = this.profile()?.bmiCategory;
    if (cat === 'Normal weight') return 'Optimal body composition range';
    if (cat === 'Overweight') return 'Focus on clean surplus or recomp';
    return 'Track protein and calories';
  }

  getProteinTarget(): number {
    const w = this.profile()?.weightKg || 75;
    return Math.round(w * 2.0); // 2g per kg
  }

  getCalorieEstimate(): number {
    const w = this.profile()?.weightKg || 75;
    const h = this.profile()?.heightCm || 178;
    const age = this.profile()?.age || 25;
    // Mifflin-St Jeor formula estimate x 1.4 activity
    const bmr = (10 * w) + (6.25 * h) - (5 * age) + 5;
    return Math.round(bmr * 1.45);
  }
}
