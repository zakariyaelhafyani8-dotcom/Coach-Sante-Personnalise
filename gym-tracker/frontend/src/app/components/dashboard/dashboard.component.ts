import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { AnalyticsService } from '../../services/analytics.service';
import { WorkoutService } from '../../services/workout.service';
import { AnalyticsResponse, WorkoutSession } from '../../models/gym.models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="container">
      <!-- Welcome Hero Banner -->
      <div class="hero-banner">
        <div class="hero-content">
          <span class="hero-tag"><i class="fa-solid fa-bolt"></i> GYM GROWTH DASHBOARD</span>
          <h1 class="hero-title">Welcome Back, <span class="highlight">{{ authService.currentUser()?.fullName || 'Athlete' }}</span></h1>
          <p class="hero-desc">View your workout stats, personal records and log your next session.</p>
          <div class="hero-actions">
            <a routerLink="/workouts" class="btn btn-primary">
              <i class="fa-solid fa-plus"></i>
              <span>Log Today's Workout</span>
            </a>
            <a routerLink="/analytics" class="btn btn-secondary">
              <i class="fa-solid fa-chart-line"></i>
              <span>View Growth Graphs</span>
            </a>
          </div>
        </div>
      </div>

      <!-- Quick Metrics Row -->
      <div class="grid grid-cols-4 gap-4 stats-grid">
        <div class="card stat-card">
          <div class="stat-icon icon-workouts">
            <i class="fa-solid fa-dumbbell"></i>
          </div>
          <div class="stat-content">
            <span class="stat-label">Past 30d Workouts</span>
            <span class="stat-value">{{ metric(analytics()?.totalWorkouts) }}</span>
            <span class="stat-meta">Training sessions</span>
          </div>
        </div>

        <div class="card stat-card">
          <div class="stat-icon icon-volume">
            <i class="fa-solid fa-weight-hanging"></i>
          </div>
          <div class="stat-content">
            <span class="stat-label">Monthly Volume</span>
            <span class="stat-value">{{ metric(analytics()?.totalVolumeKg) }} <small>kg</small></span>
            <span class="stat-meta">Tonnage lifted</span>
          </div>
        </div>

        <div class="card stat-card">
          <div class="stat-icon icon-sets">
            <i class="fa-solid fa-layer-group"></i>
          </div>
          <div class="stat-content">
            <span class="stat-label">Working Sets</span>
            <span class="stat-value">{{ metric(analytics()?.totalSets) }}</span>
            <span class="stat-meta">Hard efforts</span>
          </div>
        </div>

        <div class="card stat-card">
          <div class="stat-icon icon-prs">
            <i class="fa-solid fa-trophy"></i>
          </div>
          <div class="stat-content">
            <span class="stat-label">Personal Records</span>
            <span class="stat-value">{{ metric(analytics()?.personalRecords?.length) }}</span>
            <span class="stat-meta">Max PRs set</span>
          </div>
        </div>
      </div>

      <!-- 2 Column Section: Recent Workouts & Muscle Distribution -->
      <div class="grid grid-cols-3 gap-6 main-grid">
        <!-- Recent Workouts (2 cols) -->
        <div class="card col-span-2">
          <div class="section-card-header">
            <div>
              <h3><i class="fa-solid fa-calendar-check text-primary"></i> Recent Workout Sessions</h3>
              <p class="section-desc">Latest training sessions logged in your journal</p>
            </div>
            <a routerLink="/workouts" class="btn btn-secondary btn-sm">View All</a>
          </div>

          <div class="recent-workouts-list">
            <div *ngFor="let w of recentWorkouts()" class="recent-workout-row">
              <div class="rw-date">
                <span class="rw-day">{{ getDay(w.sessionDate) }}</span>
                <span class="rw-month">{{ getMonth(w.sessionDate) }}</span>
              </div>
              <div class="rw-details">
                <h4 class="rw-title">{{ w.title }}</h4>
                <div class="rw-exercises">
                  <span *ngFor="let we of w.exercises" class="badge" [ngClass]="'badge-' + we.muscleGroup">
                    {{ we.exerciseName }}
                  </span>
                </div>
              </div>
              <div class="rw-stats">
                <span class="rw-vol">{{ metric(w.totalVolumeKg) }} kg</span>
                <span class="rw-meta">{{ metric(w.totalSets) }} sets • {{ durationLabel(w.durationMinutes) }}</span>
              </div>
            </div>

            <div *ngIf="recentWorkouts().length === 0" class="empty-hint">
              <p>No workouts recorded yet. Click "Log Today's Workout" to get started!</p>
            </div>
          </div>
        </div>

        <!-- Muscle Growth Focus (1 col) -->
        <div class="card">
          <div class="section-card-header">
            <div>
              <h3><i class="fa-solid fa-chart-pie text-cyan"></i> Muscle Focus (30d)</h3>
              <p class="section-desc">Volume by muscle group</p>
            </div>
            <a routerLink="/analytics" class="btn btn-secondary btn-sm">Analytics</a>
          </div>

          <div class="muscle-focus-list">
            <div *ngFor="let ms of activeMuscleStats()" class="muscle-focus-item">
              <div class="mf-top">
                <span class="badge" [ngClass]="'badge-' + ms.muscleGroup">{{ ms.displayName }}</span>
                <span class="mf-vol">{{ formatNumber(ms.totalVolumeKg) }} kg</span>
              </div>
              <div class="progress-bar-wrap">
                <div class="progress-bar-fill" [style.width.%]="getPercent(ms.totalVolumeKg)"></div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Personal Records Spotlight Banner -->
      <div class="card pr-spotlight-card" *ngIf="(analytics()?.personalRecords?.length || 0) > 0">
        <div class="pr-spotlight-header">
          <div class="flex items-center gap-2">
            <i class="fa-solid fa-crown text-amber"></i>
            <h3>Top Personal Bests (PRs)</h3>
          </div>
          <a routerLink="/analytics" class="btn btn-secondary btn-sm">See Progress Graphs &rarr;</a>
        </div>

        <div class="prs-mini-grid">
          <div *ngFor="let pr of topPrs()" class="pr-mini-box">
            <span class="pr-mini-muscle badge" [ngClass]="'badge-' + pr.muscleGroup">{{ pr.muscleGroup }}</span>
            <span class="pr-mini-name">{{ pr.exerciseName }}</span>
            <div class="pr-mini-weight">{{ pr.maxWeightKg }} kg <small>× {{ pr.repsAtMaxWeight }} reps</small></div>
          </div>
        </div>
      </div>

    </div>
  `,
  styles: [`
    .hero-banner {
      background: linear-gradient(135deg, rgba(56, 189, 248, 0.15) 0%, rgba(139, 92, 246, 0.1) 100%), var(--bg-card);
      border: 1px solid rgba(56, 189, 248, 0.25);
      border-radius: var(--radius-xl);
      padding: 2.5rem 2rem;
      margin-bottom: 2rem;
      position: relative;
      overflow: hidden;
    }
    .hero-tag {
      font-size: 0.75rem;
      font-weight: 800;
      color: var(--primary);
      letter-spacing: 0.1em;
      display: inline-flex;
      align-items: center;
      gap: 0.4rem;
      background: rgba(56, 189, 248, 0.12);
      padding: 0.3rem 0.65rem;
      border-radius: 9999px;
      margin-bottom: 0.75rem;
    }
    .hero-title {
      font-size: 2.25rem;
      color: #fff;
      margin-bottom: 0.5rem;
      letter-spacing: -0.03em;
    }
    .hero-title .highlight {
      color: #38bdf8;
    }
    .hero-desc {
      color: var(--text-muted);
      font-size: 1rem;
      max-width: 600px;
      margin-bottom: 1.5rem;
    }
    .hero-actions {
      display: flex;
      gap: 1rem;
      flex-wrap: wrap;
    }
    .stats-grid {
      margin-bottom: 2rem;
    }
    .stat-card {
      display: flex;
      align-items: center;
      gap: 1.25rem;
      padding: 1.25rem;
    }
    .stat-icon {
      width: 52px;
      height: 52px;
      border-radius: 14px;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 1.4rem;
      flex-shrink: 0;
    }
    .icon-workouts { background: rgba(56, 189, 248, 0.15); color: #38bdf8; }
    .icon-volume { background: rgba(6, 182, 212, 0.15); color: #06b6d4; }
    .icon-sets { background: rgba(139, 92, 246, 0.15); color: #a78bfa; }
    .icon-prs { background: rgba(245, 158, 11, 0.15); color: #f59e0b; }
    .stat-content {
      display: flex;
      flex-direction: column;
    }
    .stat-label {
      font-size: 0.8rem;
      color: var(--text-muted);
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.05em;
    }
    .stat-value {
      font-size: 1.75rem;
      font-family: var(--font-heading);
      font-weight: 800;
      color: #fff;
      line-height: 1.1;
      margin: 0.2rem 0;
    }
    .stat-value small {
      font-size: 0.95rem;
      color: var(--text-muted);
      font-weight: 600;
    }
    .stat-meta {
      font-size: 0.75rem;
      color: var(--text-dim);
    }
    .main-grid {
      margin-bottom: 2rem;
    }
    .col-span-2 {
      grid-column: span 2;
    }
    .section-card-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 1.25rem;
    }
    .section-card-header h3 {
      font-size: 1.15rem;
      color: #fff;
    }
    .section-desc {
      font-size: 0.8rem;
      color: var(--text-muted);
    }
    .recent-workouts-list {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
    }
    .recent-workout-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 0.9rem 1rem;
      border-radius: var(--radius-md);
      background: rgba(255, 255, 255, 0.02);
      border: 1px solid var(--border-color);
      gap: 1rem;
    }
    .rw-date {
      width: 44px;
      height: 44px;
      background: rgba(56, 189, 248, 0.1);
      border-radius: var(--radius-sm);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
    }
    .rw-day {
      font-family: var(--font-heading);
      font-weight: 800;
      font-size: 1.1rem;
      color: #38bdf8;
      line-height: 1;
    }
    .rw-month {
      font-size: 0.65rem;
      font-weight: 700;
      color: var(--text-muted);
      text-transform: uppercase;
    }
    .rw-details {
      flex: 1;
      min-width: 0;
    }
    .rw-title {
      font-size: 0.95rem;
      color: #fff;
      margin-bottom: 0.3rem;
    }
    .rw-exercises {
      display: flex;
      flex-wrap: wrap;
      gap: 0.35rem;
    }
    .rw-exercises .badge {
      white-space: normal;
      text-align: left;
      overflow-wrap: anywhere;
    }
    .rw-stats {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      flex-shrink: 0;
    }
    .rw-vol {
      font-family: var(--font-heading);
      font-weight: 700;
      color: #38bdf8;
      font-size: 1rem;
    }
    .rw-meta {
      font-size: 0.75rem;
      color: var(--text-dim);
    }
    .muscle-focus-list {
      display: flex;
      flex-direction: column;
      gap: 1rem;
    }
    .muscle-focus-item {
      display: flex;
      flex-direction: column;
      gap: 0.35rem;
    }
    .mf-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .mf-vol {
      font-size: 0.85rem;
      font-weight: 700;
      color: #fff;
    }
    .progress-bar-wrap {
      width: 100%;
      height: 6px;
      background: rgba(255, 255, 255, 0.05);
      border-radius: 9999px;
      overflow: hidden;
    }
    .progress-bar-fill {
      height: 100%;
      background: linear-gradient(90deg, #38bdf8, #06b6d4);
      border-radius: 9999px;
    }
    .pr-spotlight-card {
      padding: 1.5rem;
    }
    .pr-spotlight-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 1.25rem;
    }
    .pr-spotlight-header h3 {
      font-size: 1.15rem;
      color: #fff;
    }
    .prs-mini-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
      gap: 1rem;
    }
    .pr-mini-box {
      background: rgba(255, 255, 255, 0.02);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      padding: 1rem;
      display: flex;
      flex-direction: column;
      gap: 0.3rem;
    }
    .pr-mini-muscle {
      align-self: flex-start;
      margin-bottom: 0.2rem;
    }
    .pr-mini-name {
      font-size: 0.95rem;
      font-weight: 600;
      color: #fff;
    }
    .pr-mini-weight {
      font-family: var(--font-heading);
      font-size: 1.25rem;
      font-weight: 800;
      color: #fbbf24;
    }
    .pr-mini-weight small {
      font-size: 0.75rem;
      color: var(--text-muted);
      font-weight: 500;
    }
    .text-cyan { color: #06b6d4; }
    .text-amber { color: #fbbf24; }
    .empty-hint {
      text-align: center;
      padding: 2rem;
      color: var(--text-dim);
      font-size: 0.9rem;
    }
    @media (max-width: 1024px) {
      .grid-cols-4 { grid-template-columns: repeat(2, minmax(0, 1fr)) !important; }
      .main-grid { grid-template-columns: minmax(0, 1fr) !important; }
      .col-span-2 { grid-column: auto !important; }
    }
  `]
})
export class DashboardComponent implements OnInit {
  authService = inject(AuthService);
  private analyticsService = inject(AnalyticsService);
  private workoutService = inject(WorkoutService);

  analytics = signal<AnalyticsResponse | null>(null);
  recentWorkouts = signal<WorkoutSession[]>([]);

  ngOnInit(): void {
    this.analyticsService.getAnalytics(undefined, 'MONTH').subscribe({
      next: (data) => this.analytics.set(data),
      error: (err) => console.error('Failed to load dashboard analytics', err)
    });

    this.workoutService.getWorkouts().subscribe({
      next: (data) => this.recentWorkouts.set(data.slice(0, 4)),
      error: (err) => console.error('Failed to load workouts', err)
    });
  }

  activeMuscleStats(): any[] {
    const data = this.analytics();
    if (!data || !data.muscleStats) return [];
    return data.muscleStats.filter(m => m.totalVolumeKg > 0).slice(0, 5);
  }

  topPrs(): any[] {
    const prs = this.analytics()?.personalRecords || [];
    return prs.slice(0, 4);
  }

  getPercent(vol: number): number {
    const max = Math.max(...(this.analytics()?.muscleStats || []).map(m => m.totalVolumeKg), 1);
    return Math.min(100, Math.round((vol / max) * 100));
  }

  getDay(dateStr: string): string {
    try {
      return new Date(dateStr).getDate().toString().padStart(2, '0');
    } catch {
      return '01';
    }
  }

  getMonth(dateStr: string): string {
    try {
      return new Date(dateStr).toLocaleString('default', { month: 'short' });
    } catch {
      return 'JAN';
    }
  }

  formatNumber(n: number): string {
    return Math.round(n).toLocaleString();
  }

  metric(value: number | null | undefined): string {
    return value === null || value === undefined ? '—' : Math.round(value).toLocaleString();
  }

  durationLabel(minutes: number | null | undefined): string {
    return minutes === null || minutes === undefined ? '—' : `${minutes}m`;
  }
}
