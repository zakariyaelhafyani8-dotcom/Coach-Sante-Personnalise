import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import { HealthDashboardService } from '../health-dashboard.service';
import { HealthAdherenceDto, HealthBodyProgressDto, HealthGoalsSummaryDto, HealthInsightDto, HealthNutritionSummaryDto, HealthPeriod, HealthPeriodType, HealthTrendDto, HealthTrendMetric, HealthWorkoutSummaryDto } from '../models/health-dashboard.models';
import { DashboardHeaderComponent } from './dashboard-header.component';
import { HealthOverviewComponent } from './health-overview.component';
import { NutritionOverviewComponent } from './nutrition-overview.component';
import { WorkoutOverviewComponent } from './workout-overview.component';
import { BodyProgressOverviewComponent } from './body-progress-overview.component';
import { GoalsOverviewComponent } from './goals-overview.component';
import { AdherenceOverviewComponent } from './adherence-overview.component';
import { HealthTrendsComponent } from './health-trends.component';
import { HealthInsightsComponent } from './health-insights.component';
import { DashboardLoadingComponent } from './dashboard-loading.component';
import { DashboardErrorComponent } from './dashboard-error.component';

@Component({
  selector: 'app-health-dashboard', standalone: true,
  imports: [CommonModule, DashboardHeaderComponent, HealthOverviewComponent, NutritionOverviewComponent, WorkoutOverviewComponent, BodyProgressOverviewComponent, GoalsOverviewComponent, AdherenceOverviewComponent, HealthTrendsComponent, HealthInsightsComponent, DashboardLoadingComponent, DashboardErrorComponent],
  template: `
    <div class="container health-dashboard">
      <app-dashboard-header [userName]="userName" [period]="selectedPeriod" [from]="from" [to]="to" [timezone]="timezone" [today]="today" (periodChange)="setPeriod($event)" (refresh)="reload()"></app-dashboard-header>
      <app-health-overview [nutrition]="nutrition()" [workouts]="workouts()" [bodyProgress]="bodyProgress()" [goals]="goals()" [adherence]="adherence()"></app-health-overview>
      <div class="sections">
        <app-nutrition-overview [nutrition]="nutrition()"></app-nutrition-overview><app-workout-overview [workouts]="workouts()"></app-workout-overview>
        <app-body-progress-overview [body]="bodyProgress()"></app-body-progress-overview><app-goals-overview [goals]="goals()"></app-goals-overview>
      </div>
      <app-adherence-overview [adherence]="adherence()"></app-adherence-overview>
      <div class="sections"><app-health-trends [trend]="selectedTrend()" [selected]="selectedMetric" (metricChange)="setMetric($event)"></app-health-trends><app-health-insights [insights]="insights()"></app-health-insights></div>
      <app-dashboard-loading *ngIf="loading()"></app-dashboard-loading>
      <div class="section-errors" *ngIf="sectionErrors().length"><app-dashboard-error *ngFor="let section of sectionErrors()" [title]="section + ' unavailable'" (retry)="reload()"></app-dashboard-error></div>
    </div>
  `,
  styles: [`
    .health-dashboard { max-width: 1440px; display: flex; flex-direction: column; gap: 1.25rem; }
    .sections { display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 1.25rem; margin-bottom: 0; }
    .sections > * { min-width: 0; }
    .health-dashboard ::ng-deep .card { height: 100%; }
    .section-errors { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 0.85rem; }
    @media (max-width: 768px) { .sections { grid-template-columns: 1fr; } }
  `]
})
export class HealthDashboardComponent implements OnInit {
  private readonly healthDashboard = inject(HealthDashboardService);
  private readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly reload$ = new Subject<void>();

  userName = this.auth.currentUser()?.fullName ?? '';
  selectedPeriod: HealthPeriodType = 'LAST_30_DAYS';
  from = ''; to = ''; timezone = userTimezone(); today = localDate(new Date()); selectedMetric: HealthTrendMetric = 'CALORIES';
  loading = signal(false);
  nutrition = signal<HealthNutritionSummaryDto | null>(null); workouts = signal<HealthWorkoutSummaryDto | null>(null); bodyProgress = signal<HealthBodyProgressDto | null>(null); goals = signal<HealthGoalsSummaryDto | null>(null); adherence = signal<HealthAdherenceDto | null>(null); trends = signal<HealthTrendDto[]>([]); insights = signal<HealthInsightDto[]>([]);
  selectedTrend = () => this.trends().find(trend => trend.metric === this.selectedMetric) ?? null;
  sectionErrors = signal<string[]>([]);

  ngOnInit(): void { this.reload$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.loadSections(this.period())); this.reload(); }
  reload(): void { this.reload$.next(); }
  setPeriod(period: HealthPeriod): void { this.selectedPeriod = period.period; this.from = period.from ?? ''; this.to = period.to ?? ''; this.timezone = period.timezone || 'UTC'; this.reload(); }
  setMetric(metric: HealthTrendMetric): void { this.selectedMetric = metric; }
  period(): HealthPeriod { return { period: this.selectedPeriod, from: this.selectedPeriod === 'CUSTOM' ? this.from || undefined : undefined, to: this.selectedPeriod === 'CUSTOM' ? this.to || undefined : undefined, timezone: this.timezone }; }

  private loadSections(period: HealthPeriod): void {
    this.loading.set(true); this.sectionErrors.set([]);
    const section = (name: string, request: () => void) => { try { request(); } catch { this.sectionErrors.update(errors => [...errors, name]); } };
    section('nutrition', () => this.healthDashboard.getNutrition(period).subscribe({ next: value => this.nutrition.set(value), error: () => this.sectionErrors.update(errors => [...errors, 'nutrition']) }));
    section('workouts', () => this.healthDashboard.getWorkouts(period).subscribe({ next: value => this.workouts.set(value), error: () => this.sectionErrors.update(errors => [...errors, 'workouts']) }));
    section('body', () => this.healthDashboard.getBodyProgress(period).subscribe({ next: value => this.bodyProgress.set(value), error: () => this.sectionErrors.update(errors => [...errors, 'body']) }));
    section('goals', () => this.healthDashboard.getGoals(period).subscribe({ next: value => this.goals.set(value), error: () => this.sectionErrors.update(errors => [...errors, 'goals']) }));
    section('adherence', () => this.healthDashboard.getAdherence(period).subscribe({ next: value => this.adherence.set(value), error: () => this.sectionErrors.update(errors => [...errors, 'adherence']) }));
    section('trends', () => this.healthDashboard.getTrends(period).subscribe({ next: value => this.trends.set(value.trends), error: () => this.sectionErrors.update(errors => [...errors, 'trends']) }));
    section('insights', () => this.healthDashboard.getInsights(period).subscribe({ next: value => this.insights.set(value.insights), error: () => this.sectionErrors.update(errors => [...errors, 'insights']) }));
    this.loading.set(false);
  }
}

function userTimezone(): string { try { return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'; } catch { return 'UTC'; } }
function localDate(date: Date): string { return `${date.getFullYear()}-${`${date.getMonth() + 1}`.padStart(2, '0')}-${`${date.getDate()}`.padStart(2, '0')}`; }
