import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MealLogDto, NutritionHistoryDto, NutritionHistoryPeriod } from '../../models/gym.models';
import { NutritionHistoryService } from '../../services/nutrition-history.service';
import { MealLogService } from '../../services/meal-log.service';
import { NutritionHistoryChartComponent } from './nutrition-history-chart.component';
import { NutritionDayDetailsComponent } from './nutrition-day-details.component';
import { MealListComponent } from './meal-list.component';
import { Router, RouterLink } from '@angular/router';

@Component({
  selector: 'app-nutrition-history',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, NutritionHistoryChartComponent, NutritionDayDetailsComponent, MealListComponent],
  template: `
    <div class="container history-page">
      <header class="header-section">
        <div>
          <span class="eyebrow">Nutrition</span>
          <h1 class="page-title">Historique alimentaire</h1>
          <p class="page-subtitle">Consommation réelle jour par jour sur la période sélectionnée.</p>
        </div>
        <div class="header-actions">
          <a routerLink="/nutrition/tracking" class="btn btn-secondary">Suivi du jour</a>
          <a routerLink="/nutrition/tracking/goals" class="btn btn-secondary">Objectifs</a>
        </div>
      </header>

      <section class="card filters">
        <label class="filter-field">
          <span>Période</span>
          <select class="form-control" [(ngModel)]="period" (ngModelChange)="period = $event; page = 0; load()">
            <option value="TODAY">Aujourd'hui</option>
            <option value="LAST_7_DAYS">7 jours</option>
            <option value="LAST_30_DAYS">30 jours</option>
            <option value="LAST_90_DAYS">90 jours</option>
            <option value="CUSTOM">Personnalisée</option>
          </select>
        </label>
        <label class="filter-field" *ngIf="period === 'CUSTOM'">
          <span>Du</span>
          <input class="form-control" type="date" [(ngModel)]="from" (ngModelChange)="from = $event; page = 0; load()" />
        </label>
        <label class="filter-field" *ngIf="period === 'CUSTOM'">
          <span>Au</span>
          <input class="form-control" type="date" [(ngModel)]="to" (ngModelChange)="to = $event; page = 0; load()" />
        </label>
        <span class="timezone-pill"><i class="fa-regular fa-clock"></i> {{ timezone }}</span>
      </section>

      <p *ngIf="error()" class="error-banner" role="alert">{{ error() }}</p>

      <div *ngIf="loading()" class="skeleton-grid">
        <span class="skeleton" style="height:260px"></span>
        <span class="skeleton" style="height:260px"></span>
      </div>

      <ng-container *ngIf="!loading()">
        <div class="charts-grid">
          <section class="card chart-card"><div class="chart-head"><h3>Calories</h3><span class="badge badge-primary">kcal</span></div><app-nutrition-history-chart [data]="days()" type="calories"></app-nutrition-history-chart></section>
          <section class="card chart-card"><div class="chart-head"><h3>Protéines</h3><span class="badge badge-primary">g</span></div><app-nutrition-history-chart [data]="days()" type="proteinG"></app-nutrition-history-chart></section>
          <section class="card chart-card"><div class="chart-head"><h3>Glucides</h3><span class="badge badge-primary">g</span></div><app-nutrition-history-chart [data]="days()" type="carbohydratesG"></app-nutrition-history-chart></section>
          <section class="card chart-card"><div class="chart-head"><h3>Lipides</h3><span class="badge badge-primary">g</span></div><app-nutrition-history-chart [data]="days()" type="fatG"></app-nutrition-history-chart></section>
          <section class="card chart-card"><div class="chart-head"><h3>Fibres</h3><span class="badge badge-primary">g</span></div><app-nutrition-history-chart [data]="days()" type="fiberG"></app-nutrition-history-chart></section>
        </div>

        <section class="card days-card">
          <div class="section-header"><h2>Journées</h2><span class="badge badge-neutral">{{ days().length }}</span></div>
          <p *ngIf="!days().length" class="hint">Aucune consommation sur cette période.</p>
          <div class="day-list">
            <button type="button" class="day-row" *ngFor="let day of days(); trackBy: trackDay" (click)="selectDay(day)">
              <span class="day-date">{{ day.date }}</span>
              <span class="day-meta">{{ day.mealCount }} repas</span>
              <span class="day-cal">{{ format(day.calories) }} kcal</span>
              <span class="badge badge-warning" *ngIf="day.hasPartialNutritionData">partiel</span>
            </button>
          </div>
        </section>

        <app-nutrition-day-details [day]="selectedDay()"></app-nutrition-day-details>
        <app-meal-list [meals]="selectedMeals()" (opened)="open($event)" (edit)="open($event)"></app-meal-list>

        <div class="pagination">
          <button class="btn btn-secondary btn-sm" [disabled]="page === 0" (click)="previousPage()">Précédent</button>
          <span>Page {{ page + 1 }} / {{ totalPages() }}</span>
          <button class="btn btn-secondary btn-sm" [disabled]="page + 1 >= totalPages()" (click)="nextPage()">Suivant</button>
        </div>
      </ng-container>
    </div>
  `,
  styles: [`
    .history-page { max-width: 1200px; display: flex; flex-direction: column; gap: 1.25rem; }
    .header-actions { display: flex; gap: 0.5rem; flex-wrap: wrap; }
    .filters { display: flex; flex-wrap: wrap; gap: 0.85rem; align-items: flex-end; }
    .filter-field { display: flex; flex-direction: column; gap: 0.35rem; font-size: var(--fs-xs); color: var(--text-muted); }
    .filter-field .form-control { min-width: 170px; }
    .timezone-pill { display: inline-flex; align-items: center; gap: 0.4rem; font-size: var(--fs-xs); color: var(--text-muted); padding: 0.35rem 0.75rem; border-radius: var(--radius-pill); border: 1px solid var(--border-color); }
    .charts-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: 1.25rem; }
    .chart-card { display: flex; flex-direction: column; gap: 0.75rem; }
    .chart-head { display: flex; align-items: center; justify-content: space-between; }
    .chart-head h3 { font-size: var(--fs-h3); }
    .skeleton-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: 1.25rem; }
    .day-list { display: flex; flex-direction: column; gap: 0.4rem; }
    .day-row {
      display: grid; grid-template-columns: 1.1fr 1fr 1fr auto; align-items: center; gap: 0.6rem;
      width: 100%; text-align: left; padding: 0.7rem 0.85rem;
      border: 1px solid var(--border-color); border-radius: var(--radius-md);
      background: rgba(148, 163, 184, 0.03); color: var(--text-secondary); cursor: pointer;
      transition: all var(--duration-fast) var(--ease-out);
    }
    .day-row:hover { border-color: rgba(56, 189, 248, 0.35); background: var(--primary-soft); }
    .day-date { font-weight: 600; color: var(--text-primary); }
    .day-cal { font-weight: 700; color: var(--primary); font-variant-numeric: tabular-nums; }
    .pagination { display: flex; justify-content: space-between; align-items: center; gap: 0.5rem; }
    app-nutrition-history-chart { display: block; }
    app-nutrition-day-details, app-meal-list { display: block; }
    @media (max-width: 640px) {
      .day-row { grid-template-columns: 1fr 1fr; }
      .filter-field { flex: 1; }
      .filter-field .form-control { min-width: 0; width: 100%; }
    }
  `]
})
export class NutritionHistoryComponent implements OnInit {
  private historyService = inject(NutritionHistoryService);
  private mealsService = inject(MealLogService);
  private router = inject(Router);

  period: NutritionHistoryPeriod = 'LAST_30_DAYS';
  from = '';
  to = '';
  page = 0;
  pageSize = 20;
  timezone = userTimezone();
  days = signal<NutritionHistoryDto[]>([]);
  totalPages = signal(1);
  loading = signal(false);
  error = signal<string | null>(null);
  selectedDay = signal<NutritionHistoryDto | null>(null);
  selectedMeals = signal<MealLogDto[]>([]);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true); this.error.set(null);
    this.historyService.getHistory({ period: this.period, from: this.period === 'CUSTOM' ? this.from : undefined, to: this.period === 'CUSTOM' ? this.to : undefined, timezone: this.timezone, page: this.page, size: this.pageSize }).subscribe({
      next: result => { this.days.set(result.content); this.totalPages.set(Math.max(1, result.totalPages)); this.loading.set(false); },
      error: () => { this.loading.set(false); this.error.set('Impossible de charger l’historique.'); }
    });
  }

  selectDay(day: NutritionHistoryDto): void {
    this.selectedDay.set(day);
    this.mealsService.getMeals({ date: day.date, size: 100 }).subscribe({ next: result => this.selectedMeals.set(result.content), error: () => this.selectedMeals.set([]) });
  }

  open(meal: MealLogDto): void { void this.router.navigate(['/nutrition/tracking/meals', meal.id]); }
  previousPage(): void { if (this.page > 0) { this.page--; this.load(); } }
  nextPage(): void { if (this.page + 1 < this.totalPages()) { this.page++; this.load(); } }
  trackDay(_: number, day: NutritionHistoryDto): string { return day.date; }
  format(value: number | null | undefined): string { return value === null || value === undefined ? '—' : `${Math.round(value * 100) / 100}`; }
}

function userTimezone(): string { try { return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'; } catch { return 'UTC'; } }
