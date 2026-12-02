import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MealLogDto, NutritionHistoryDto, NutritionHistoryPeriod } from '../../models/gym.models';
import { NutritionHistoryService } from '../../services/nutrition-history.service';
import { MealLogService } from '../../services/meal-log.service';
import { NutritionHistoryChartComponent } from './nutrition-history-chart.component';
import { NutritionDayDetailsComponent } from './nutrition-day-details.component';
import { MealListComponent } from './meal-list.component';
import { Router } from '@angular/router';

@Component({
  selector: 'app-nutrition-history',
  standalone: true,
  imports: [CommonModule, FormsModule, NutritionHistoryChartComponent, NutritionDayDetailsComponent, MealListComponent],
  template: `
    <div class="container">
      <h1>Historique alimentaire</h1>
      <section class="filters card">
        <label>Période<select [(ngModel)]="period" (ngModelChange)="period = $event; page = 0; load()"><option value="TODAY">Aujourd’hui</option><option value="LAST_7_DAYS">7 jours</option><option value="LAST_30_DAYS">30 jours</option><option value="LAST_90_DAYS">90 jours</option><option value="CUSTOM">Personnalisée</option></select></label>
        <label *ngIf="period === 'CUSTOM'">Du<input type="date" [(ngModel)]="from" (ngModelChange)="from = $event; page = 0; load()" /></label>
        <label *ngIf="period === 'CUSTOM'">Au<input type="date" [(ngModel)]="to" (ngModelChange)="to = $event; page = 0; load()" /></label>
        <span>{{ timezone }}</span>
      </section>

      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p><p *ngIf="loading()">Chargement…</p>
      <app-nutrition-history-chart [data]="days()" type="calories"></app-nutrition-history-chart>
      <app-nutrition-history-chart [data]="days()" type="proteinG"></app-nutrition-history-chart>
      <app-nutrition-history-chart [data]="days()" type="carbohydratesG"></app-nutrition-history-chart>
      <app-nutrition-history-chart [data]="days()" type="fatG"></app-nutrition-history-chart>
      <app-nutrition-history-chart [data]="days()" type="fiberG"></app-nutrition-history-chart>

      <section class="card"><h2>Journées</h2><p *ngIf="!days().length">Aucune consommation sur cette période.</p><button type="button" class="day-row" *ngFor="let day of days(); trackBy: trackDay" (click)="selectDay(day)">{{ day.date }} · {{ day.mealCount }} repas · {{ format(day.calories) }} kcal<span *ngIf="day.hasPartialNutritionData"> · partiel</span></button></section>
      <app-nutrition-day-details [day]="selectedDay()"></app-nutrition-day-details>
      <app-meal-list [meals]="selectedMeals()" (opened)="open($event)" (edit)="open($event)"></app-meal-list>

      <div class="pagination"><button class="btn btn-secondary" [disabled]="page === 0" (click)="previousPage()">Précédent</button><span>Page {{ page + 1 }} / {{ totalPages() }}</span><button class="btn btn-secondary" [disabled]="page + 1 >= totalPages()" (click)="nextPage()">Suivant</button></div>
    </div>
  `,
  styles: [`.container { max-width:1100px; margin:0 auto; padding:1.5rem; } .filters { display:flex; flex-wrap:wrap; gap:.75rem; align-items:end; margin-bottom:1rem; } .day-row { display:block; width:100%; text-align:left; padding:.55rem; border:1px solid var(--border-color); border-radius:8px; background:transparent; color:inherit; cursor:pointer; margin:.3rem 0; } .pagination { display:flex; justify-content:space-between; align-items:center; } .error { color:#f87171; } app-nutrition-history-chart { display:block; margin:1rem 0; }`]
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
