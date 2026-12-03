import { Component, ElementRef, OnInit, ViewChild, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AnalyticsService } from '../../services/analytics.service';
import { AnalyticsResponse, GrowthDataPoint, MuscleGroup } from '../../models/gym.models';
import { Chart, registerables } from 'chart.js';

Chart.register(...registerables);

@Component({
  selector: 'app-analytics',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <!-- Page Header -->
      <div class="analytics-header">
        <div>
          <h1 class="page-title">Growth & Performance Analytics</h1>
          <p class="page-subtitle">Track your progressive overload, weight lifted, and rep growth over time</p>
        </div>

        <!-- Period Toggle Buttons (Week / Month / 90 Days / All) -->
        <div class="period-selector">
          <button
            class="period-btn"
            [class.active]="selectedPeriod() === 'WEEK'"
            (click)="setPeriod('WEEK')">
            <i class="fa-solid fa-calendar-day"></i> Week (7d)
          </button>
          <button
            class="period-btn"
            [class.active]="selectedPeriod() === 'MONTH'"
            (click)="setPeriod('MONTH')">
            <i class="fa-solid fa-calendar-week"></i> Month (30d)
          </button>
          <button
            class="period-btn"
            [class.active]="selectedPeriod() === '3MONTHS'"
            (click)="setPeriod('3MONTHS')">
            <i class="fa-solid fa-calendar"></i> 90 Days
          </button>
          <button
            class="period-btn"
            [class.active]="selectedPeriod() === 'ALL'"
            (click)="setPeriod('ALL')">
            <i class="fa-solid fa-infinity"></i> All Time
          </button>
        </div>
      </div>

      <!-- Muscle Filter Pills -->
      <div class="muscle-pills-bar">
        <span class="pills-label"><i class="fa-solid fa-filter"></i> Target Muscle:</span>
        <div class="pills-scroll">
          <button
            class="muscle-pill"
            [class.active]="selectedMuscle() === 'ALL'"
            (click)="setMuscle('ALL')">
            All Muscles
          </button>
          <button
            *ngFor="let m of muscleGroups"
            class="muscle-pill"
            [class.active]="selectedMuscle() === m.key"
            (click)="setMuscle(m.key)">
            {{ m.label }}
          </button>
        </div>
      </div>

      <!-- Overview Stats Row -->
      <div class="grid grid-cols-4 gap-4 stats-grid">
        <div class="card stat-card">
          <div class="stat-icon icon-volume">
            <i class="fa-solid fa-dumbbell"></i>
          </div>
          <div class="stat-content">
            <span class="stat-label">Total Volume Lifted</span>
            <span class="stat-value">{{ metric(analytics()?.totalVolumeKg) }} <small>kg</small></span>
            <span class="stat-meta">Weight × Reps in {{ getPeriodLabel() }}</span>
          </div>
        </div>

        <div class="card stat-card">
          <div class="stat-icon icon-workouts">
            <i class="fa-solid fa-fire"></i>
          </div>
          <div class="stat-content">
            <span class="stat-label">Workouts Logged</span>
            <span class="stat-value">{{ metric(analytics()?.totalWorkouts) }}</span>
            <span class="stat-meta">Sessions recorded</span>
          </div>
        </div>

        <div class="card stat-card">
          <div class="stat-icon icon-sets">
            <i class="fa-solid fa-layer-group"></i>
          </div>
          <div class="stat-content">
            <span class="stat-label">Total Working Sets</span>
            <span class="stat-value">{{ metric(analytics()?.totalSets) }}</span>
            <span class="stat-meta">Hard sets completed</span>
          </div>
        </div>

        <div class="card stat-card">
          <div class="stat-icon icon-reps">
            <i class="fa-solid fa-repeat"></i>
          </div>
          <div class="stat-content">
            <span class="stat-label">Total Repetitions</span>
            <span class="stat-value">{{ metric(analytics()?.totalReps) }}</span>
            <span class="stat-meta">Reps under tension</span>
          </div>
        </div>
      </div>

      <!-- Specific Exercise Filter (Optional within Muscle) -->
      <div class="card filter-card" *ngIf="availableExercises().length > 0">
        <div class="flex items-center justify-between flex-wrap gap-3">
          <div class="flex items-center gap-2">
            <i class="fa-solid fa-crosshairs text-primary"></i>
            <span class="font-bold">Filter By Specific Exercise:</span>
          </div>
          <div class="flex items-center gap-2 flex-wrap">
            <button
              class="exercise-filter-tag"
              [class.active]="selectedExercise() === 'ALL'"
              (click)="selectExercise('ALL')">
              All in {{ selectedMuscle() }}
            </button>
            <button
              *ngFor="let ex of availableExercises()"
              class="exercise-filter-tag"
              [class.active]="selectedExercise() === ex"
              (click)="selectExercise(ex)">
              {{ ex }}
            </button>
          </div>
        </div>
      </div>

      <!-- Graphs Section -->
      <div class="grid grid-cols-2 gap-6 charts-grid">
        <!-- Graph 1: Weight & 1RM Progression -->
        <div class="card chart-card">
          <div class="chart-header">
            <div>
              <h3>Weight & 1RM Progression</h3>
              <p class="chart-desc">Max training weight (kg) and calculated 1-Rep Max over {{ getPeriodLabel() }}</p>
            </div>
            <span class="chart-badge weight-badge">
              <i class="fa-solid fa-arrow-trend-up"></i> Progressive Overload
            </span>
          </div>
          <div class="chart-container">
            <canvas #weightChartCanvas></canvas>
          </div>
        </div>

        <!-- Graph 2: Reps & Total Volume -->
        <div class="card chart-card">
          <div class="chart-header">
            <div>
              <h3>Reps & Volume Progression</h3>
              <p class="chart-desc">Total repetitions & cumulative volume per session</p>
            </div>
            <span class="chart-badge volume-badge">
              <i class="fa-solid fa-chart-column"></i> Volume Growth
            </span>
          </div>
          <div class="chart-container">
            <canvas #repsChartCanvas></canvas>
          </div>
        </div>
      </div>

      <!-- Muscle Volume Distribution & Growth Stats -->
      <div class="grid grid-cols-3 gap-6 muscle-details-grid">
        <!-- Distribution Chart -->
        <div class="card chart-card">
          <div class="chart-header">
            <div>
              <h3>Muscle Volume Balance</h3>
              <p class="chart-desc">Training distribution by muscle group</p>
            </div>
          </div>
          <div class="chart-container donut-container">
            <canvas #donutChartCanvas></canvas>
          </div>
        </div>

        <!-- Muscle Breakdown Cards (2 Cols) -->
        <div class="card muscle-breakdown-card col-span-2">
          <div class="chart-header">
            <div>
              <h3>Muscle Group Breakdown</h3>
              <p class="chart-desc">Volume and peak weights achieved during {{ getPeriodLabel() }}</p>
            </div>
          </div>
          
          <div class="muscle-stats-list" tabindex="0" role="region" aria-label="Muscle volume distribution">
            <div *ngFor="let ms of analytics()?.muscleStats" class="muscle-stat-row">
              <div class="ms-muscle">
                <span class="badge" [ngClass]="'badge-' + ms.muscleGroup">{{ ms.displayName }}</span>
                <span class="ms-top-exercise" *ngIf="ms.topExercise !== 'None'">
                  Top: <strong>{{ ms.topExercise }}</strong>
                </span>
              </div>
              <div class="ms-metrics">
                <div class="ms-metric-box">
                  <span class="m-val">{{ ms.totalSets }}</span>
                  <span class="m-lbl">Sets</span>
                </div>
                <div class="ms-metric-box">
                  <span class="m-val">{{ ms.maxWeightKg }} kg</span>
                  <span class="m-lbl">Peak Weight</span>
                </div>
                <div class="ms-metric-box">
                  <span class="m-val">{{ formatNumber(ms.totalVolumeKg) }} kg</span>
                  <span class="m-lbl">Volume</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Personal Records (PRs) Gallery -->
      <div class="card prs-section">
        <div class="chart-header">
          <div>
            <h3><i class="fa-solid fa-trophy highlight-icon"></i> All-Time Personal Records (PRs)</h3>
            <p class="chart-desc">Your highest weights lifted and max single-workout volumes</p>
          </div>
        </div>

        <div class="prs-grid">
          <div *ngFor="let pr of analytics()?.personalRecords" class="pr-card">
            <div class="pr-card-header">
              <span class="badge" [ngClass]="'badge-' + pr.muscleGroup">{{ pr.muscleGroup }}</span>
              <span class="pr-date">{{ pr.achievedDate | date:'mediumDate' }}</span>
            </div>
            <h4 class="pr-exercise-name">{{ pr.exerciseName }}</h4>
            <div class="pr-stats-row">
              <div class="pr-stat">
                <span class="pr-stat-val">{{ pr.maxWeightKg }} <small>kg</small></span>
                <span class="pr-stat-sub">× {{ pr.repsAtMaxWeight }} reps</span>
              </div>
              <div class="pr-stat volume-pr">
                <span class="pr-stat-val">{{ formatNumber(pr.maxVolumeKg) }} <small>kg</small></span>
                <span class="pr-stat-sub">Session Volume</span>
              </div>
            </div>
          </div>
        </div>
      </div>

    </div>
  `,
  styles: [`
    .analytics-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 1.5rem;
      margin-bottom: 1.5rem;
    }
    .page-title {
      font-size: 2rem;
      color: #fff;
    }
    .page-subtitle {
      color: var(--text-muted);
      font-size: 0.95rem;
      margin-top: 0.25rem;
    }
    .period-selector {
      display: flex;
      background: var(--bg-card);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      padding: 0.3rem;
      gap: 0.3rem;
    }
    .period-btn {
      background: transparent;
      border: none;
      color: var(--text-muted);
      padding: 0.5rem 0.9rem;
      border-radius: var(--radius-sm);
      font-size: 0.85rem;
      font-weight: 600;
      cursor: pointer;
      display: flex;
      align-items: center;
      gap: 0.4rem;
      transition: all 0.2s ease;
    }
    .period-btn:hover {
      color: #fff;
    }
    .period-btn.active {
      background: var(--primary);
      color: #03202e;
      box-shadow: 0 2px 10px rgba(56, 189, 248, 0.4);
    }
    .muscle-pills-bar {
      display: flex;
      align-items: center;
      gap: 1rem;
      margin-bottom: 1.5rem;
      background: rgba(17, 24, 39, 0.6);
      border: 1px solid var(--border-color);
      padding: 0.75rem 1.25rem;
      border-radius: var(--radius-lg);
    }
    .pills-label {
      font-size: 0.85rem;
      font-weight: 700;
      color: var(--text-muted);
      white-space: nowrap;
      display: flex;
      align-items: center;
      gap: 0.4rem;
    }
    .pills-scroll {
      display: flex;
      gap: 0.5rem;
      overflow-x: auto;
      padding-bottom: 0.2rem;
    }
    .muscle-pill {
      background: rgba(255, 255, 255, 0.05);
      border: 1px solid var(--border-color);
      color: var(--text-muted);
      padding: 0.4rem 0.9rem;
      border-radius: 9999px;
      font-size: 0.825rem;
      font-weight: 600;
      cursor: pointer;
      white-space: nowrap;
      transition: all 0.2s;
    }
    .muscle-pill:hover {
      background: rgba(255, 255, 255, 0.1);
      color: #fff;
    }
    .muscle-pill.active {
      background: linear-gradient(135deg, #38bdf8 0%, #0ea5e9 100%);
      color: #03202e;
      border-color: #38bdf8;
      box-shadow: 0 4px 12px rgba(56, 189, 248, 0.35);
    }
    .stats-grid {
      margin-bottom: 1.5rem;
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
    .icon-volume { background: rgba(56, 189, 248, 0.15); color: #38bdf8; }
    .icon-workouts { background: rgba(249, 115, 22, 0.15); color: #f97316; }
    .icon-sets { background: rgba(139, 92, 246, 0.15); color: #a78bfa; }
    .icon-reps { background: rgba(6, 182, 212, 0.15); color: #06b6d4; }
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
    .filter-card {
      margin-bottom: 1.5rem;
      padding: 0.9rem 1.25rem;
      background: rgba(17, 24, 39, 0.5);
    }
    .exercise-filter-tag {
      background: rgba(255, 255, 255, 0.05);
      border: 1px solid var(--border-color);
      color: var(--text-muted);
      padding: 0.3rem 0.75rem;
      border-radius: var(--radius-sm);
      font-size: 0.8rem;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.2s;
    }
    .exercise-filter-tag:hover {
      background: rgba(255, 255, 255, 0.1);
      color: #fff;
    }
    .exercise-filter-tag.active {
      background: var(--secondary-hover);
      color: #fff;
      border-color: var(--secondary-hover);
    }
    .charts-grid {
      margin-bottom: 1.5rem;
    }
    .chart-card {
      padding: 1.5rem;
      display: flex;
      flex-direction: column;
    }
    .chart-header {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      margin-bottom: 1.25rem;
      gap: 1rem;
    }
    .chart-header h3 {
      font-size: 1.2rem;
      color: #fff;
    }
    .chart-desc {
      font-size: 0.825rem;
      color: var(--text-muted);
      margin-top: 0.2rem;
    }
    .chart-badge {
      display: inline-flex;
      align-items: center;
      gap: 0.35rem;
      padding: 0.25rem 0.65rem;
      border-radius: var(--radius-sm);
      font-size: 0.75rem;
      font-weight: 700;
      letter-spacing: 0.04em;
    }
    .weight-badge { background: rgba(56, 189, 248, 0.15); color: #38bdf8; }
    .volume-badge { background: rgba(6, 182, 212, 0.15); color: #06b6d4; }
    .chart-container {
      position: relative;
      height: 320px;
      width: 100%;
    }
    .donut-container {
      height: 260px;
    }
    .muscle-details-grid {
      margin-bottom: 1.5rem;
    }
    .col-span-2 {
      grid-column: span 2;
    }
    .muscle-stats-list {
      display: flex;
      flex-direction: column;
      gap: 0.75rem;
      max-height: 300px;
      overflow-y: auto;
      padding-right: 0.5rem;
    }
    .muscle-stat-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 0.75rem 1rem;
      border-radius: var(--radius-md);
      background: rgba(255, 255, 255, 0.02);
      border: 1px solid var(--border-color);
      gap: 1rem;
    }
    .ms-muscle {
      display: flex;
      flex-direction: column;
      gap: 0.25rem;
    }
    .ms-top-exercise {
      font-size: 0.75rem;
      color: var(--text-dim);
    }
    .ms-top-exercise strong {
      color: var(--text-muted);
    }
    .ms-metrics {
      display: flex;
      align-items: center;
      gap: 1.25rem;
    }
    .ms-metric-box {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
    }
    .m-val {
      font-family: var(--font-heading);
      font-weight: 700;
      font-size: 0.95rem;
      color: #fff;
    }
    .m-lbl {
      font-size: 0.7rem;
      color: var(--text-dim);
      text-transform: uppercase;
    }
    .prs-section {
      padding: 1.5rem;
    }
    .highlight-icon {
      color: #fbbf24;
      margin-right: 0.4rem;
    }
    .prs-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
      gap: 1rem;
      margin-top: 1rem;
    }
    .pr-card {
      background: rgba(255, 255, 255, 0.02);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      padding: 1rem 1.25rem;
      transition: all 0.2s;
    }
    .pr-card:hover {
      border-color: rgba(251, 191, 36, 0.4);
      transform: translateY(-2px);
    }
    .pr-card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.5rem;
    }
    .pr-date {
      font-size: 0.75rem;
      color: var(--text-dim);
    }
    .pr-exercise-name {
      font-size: 1rem;
      color: #fff;
      margin-bottom: 0.75rem;
    }
    .pr-stats-row {
      display: flex;
      justify-content: space-between;
      border-top: 1px dashed var(--border-color);
      padding-top: 0.6rem;
    }
    .pr-stat {
      display: flex;
      flex-direction: column;
    }
    .pr-stat-val {
      font-family: var(--font-heading);
      font-size: 1.25rem;
      font-weight: 800;
      color: #fbbf24;
    }
    .volume-pr .pr-stat-val {
      color: #38bdf8;
    }
    .pr-stat-sub {
      font-size: 0.75rem;
      color: var(--text-muted);
    }
    @media (max-width: 1024px) {
      .grid-cols-4 { grid-template-columns: repeat(2, 1fr) !important; }
      .grid-cols-2 { grid-template-columns: 1fr !important; }
      .muscle-details-grid { grid-template-columns: 1fr !important; }
      .col-span-2 { grid-column: auto !important; }
    }
    @media (max-width: 640px) {
      .grid-cols-4 { grid-template-columns: 1fr !important; }
    }
    @media (max-width: 480px) {
      .period-selector { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); width: 100%; }
      .period-btn { justify-content: center; }
    }
  `]
})
export class AnalyticsComponent implements OnInit {
  private analyticsService = inject(AnalyticsService);

  @ViewChild('weightChartCanvas') weightCanvas!: ElementRef<HTMLCanvasElement>;
  @ViewChild('repsChartCanvas') repsCanvas!: ElementRef<HTMLCanvasElement>;
  @ViewChild('donutChartCanvas') donutCanvas!: ElementRef<HTMLCanvasElement>;

  selectedPeriod = signal<string>('MONTH');
  selectedMuscle = signal<string>('ALL');
  selectedExercise = signal<string>('ALL');

  analytics = signal<AnalyticsResponse | null>(null);
  loading = signal<boolean>(false);

  private weightChart: Chart | null = null;
  private repsChart: Chart | null = null;
  private donutChart: Chart | null = null;

  muscleGroups = [
    { key: 'CHEST', label: 'Chest' },
    { key: 'BACK', label: 'Back' },
    { key: 'LEGS', label: 'Legs' },
    { key: 'SHOULDERS', label: 'Shoulders' },
    { key: 'BICEPS', label: 'Biceps' },
    { key: 'TRICEPS', label: 'Triceps' },
    { key: 'CORE', label: 'Core' },
    { key: 'CALVES', label: 'Calves' }
  ];

  ngOnInit(): void {
    this.fetchData();
  }

  setPeriod(period: string): void {
    this.selectedPeriod.set(period);
    this.fetchData();
  }

  setMuscle(muscle: string): void {
    this.selectedMuscle.set(muscle);
    this.selectedExercise.set('ALL');
    this.fetchData();
  }

  selectExercise(exercise: string): void {
    this.selectedExercise.set(exercise);
    this.renderCharts();
  }

  getPeriodLabel(): string {
    switch (this.selectedPeriod()) {
      case 'WEEK': return 'Past 7 Days (Week)';
      case 'MONTH': return 'Past 30 Days (Month)';
      case '3MONTHS': return 'Past 90 Days';
      case 'ALL': return 'All Time';
      default: return 'Month';
    }
  }

  availableExercises(): string[] {
    const data = this.analytics();
    if (!data || !data.timeline) return [];
    const set = new Set<string>();
    data.timeline.forEach(dp => set.add(dp.exerciseName));
    return Array.from(set).sort();
  }

  fetchData(): void {
    this.loading.set(true);
    const m = this.selectedMuscle();
    const muscleParam = m === 'ALL' ? undefined : (m as MuscleGroup);

    this.analyticsService.getAnalytics(muscleParam, this.selectedPeriod()).subscribe({
      next: (res) => {
        this.analytics.set(res);
        this.loading.set(false);
        setTimeout(() => this.renderCharts(), 50);
      },
      error: (err) => {
        console.error('Failed to load analytics', err);
        this.loading.set(false);
      }
    });
  }

  renderCharts(): void {
    const data = this.analytics();
    if (!data) return;

    // Filter timeline by selectedExercise if not ALL
    let filteredTimeline = data.timeline;
    if (this.selectedExercise() !== 'ALL') {
      filteredTimeline = data.timeline.filter(dp => dp.exerciseName === this.selectedExercise());
    }

    this.renderWeightChart(filteredTimeline);
    this.renderRepsChart(filteredTimeline);
    this.renderDonutChart(data.muscleStats);
  }

  private renderWeightChart(timeline: GrowthDataPoint[]): void {
    if (!this.weightCanvas) return;
    if (this.weightChart) this.weightChart.destroy();

    const labels = timeline.map(dp => `${dp.date} (${dp.exerciseName.split(' ')[0]})`);
    const maxWeights = timeline.map(dp => dp.maxWeight);
    const estimated1RMs = timeline.map(dp => dp.estimated1RM);

    const ctx = this.weightCanvas.nativeElement.getContext('2d');
    if (!ctx) return;

    this.weightChart = new Chart(ctx, {
      type: 'line',
      data: {
        labels: labels,
        datasets: [
          {
            label: 'Max Lifted Weight (kg)',
            data: maxWeights,
            borderColor: '#38bdf8',
            backgroundColor: 'rgba(56, 189, 248, 0.12)',
            fill: true,
            tension: 0.35,
            pointBackgroundColor: '#38bdf8',
            pointRadius: 5,
            pointHoverRadius: 7
          },
          {
            label: 'Estimated 1RM (kg)',
            data: estimated1RMs,
            borderColor: '#8b5cf6',
            borderDash: [5, 5],
            pointBackgroundColor: '#8b5cf6',
            tension: 0.35,
            pointRadius: 4
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: {
            position: 'top',
            labels: { color: '#9ca3af', font: { family: 'Plus Jakarta Sans', size: 12 } }
          },
          tooltip: {
            callbacks: {
              afterLabel: (ctx) => {
                const dp = timeline[ctx.dataIndex];
                return `Exercise: ${dp.exerciseName}\nReps @ Max: ${dp.bestReps}`;
              }
            }
          }
        },
        scales: {
          x: {
            grid: { color: 'rgba(255, 255, 255, 0.05)' },
            ticks: { color: '#6b7280', maxRotation: 45 }
          },
          y: {
            grid: { color: 'rgba(255, 255, 255, 0.05)' },
            ticks: { color: '#6b7280' },
            title: { display: true, text: 'Weight (kg)', color: '#9ca3af' }
          }
        }
      }
    });
  }

  private renderRepsChart(timeline: GrowthDataPoint[]): void {
    if (!this.repsCanvas) return;
    if (this.repsChart) this.repsChart.destroy();

    const labels = timeline.map(dp => `${dp.date} (${dp.exerciseName.split(' ')[0]})`);
    const totalReps = timeline.map(dp => dp.totalReps);
    const volumes = timeline.map(dp => dp.volumeKg);

    const ctx = this.repsCanvas.nativeElement.getContext('2d');
    if (!ctx) return;

    this.repsChart = new Chart(ctx, {
      type: 'bar',
      data: {
        labels: labels,
        datasets: [
          {
            type: 'bar',
            label: 'Total Reps',
            data: totalReps,
            backgroundColor: 'rgba(6, 182, 212, 0.7)',
            borderRadius: 6,
            yAxisID: 'y'
          },
          {
            type: 'line',
            label: 'Volume (kg)',
            data: volumes,
            borderColor: '#f59e0b',
            backgroundColor: 'transparent',
            tension: 0.3,
            pointBackgroundColor: '#f59e0b',
            pointRadius: 4,
            yAxisID: 'y1'
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: {
            position: 'top',
            labels: { color: '#9ca3af', font: { family: 'Plus Jakarta Sans', size: 12 } }
          }
        },
        scales: {
          x: {
            grid: { color: 'rgba(255, 255, 255, 0.05)' },
            ticks: { color: '#6b7280', maxRotation: 45 }
          },
          y: {
            position: 'left',
            grid: { color: 'rgba(255, 255, 255, 0.05)' },
            ticks: { color: '#6b7280' },
            title: { display: true, text: 'Reps', color: '#06b6d4' }
          },
          y1: {
            position: 'right',
            grid: { drawOnChartArea: false },
            ticks: { color: '#6b7280' },
            title: { display: true, text: 'Volume (kg)', color: '#f59e0b' }
          }
        }
      }
    });
  }

  private renderDonutChart(muscleStats: any[]): void {
    if (!this.donutCanvas) return;
    if (this.donutChart) this.donutChart.destroy();

    const activeStats = (muscleStats || []).filter(ms => ms.totalVolumeKg > 0);
    const labels = activeStats.map(ms => ms.displayName);
    const data = activeStats.map(ms => ms.totalVolumeKg);

    const colors = [
      '#f43f5e', '#8b5cf6', '#38bdf8', '#f59e0b',
      '#8b5cf6', '#06b6d4', '#f97316', '#14b8a6'
    ];

    const ctx = this.donutCanvas.nativeElement.getContext('2d');
    if (!ctx) return;

    this.donutChart = new Chart(ctx, {
      type: 'doughnut',
      data: {
        labels: labels,
        datasets: [{
          data: data,
          backgroundColor: colors.slice(0, labels.length),
          borderWidth: 2,
          borderColor: '#111827'
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: {
            position: 'right',
            labels: { color: '#9ca3af', font: { family: 'Plus Jakarta Sans', size: 11 } }
          }
        },
        cutout: '65%'
      }
    });
  }

  formatNumber(val: number): string {
    return Math.round(val).toLocaleString();
  }

  metric(val: number | null | undefined): string {
    return val === null || val === undefined ? '—' : Math.round(val).toLocaleString();
  }
}
