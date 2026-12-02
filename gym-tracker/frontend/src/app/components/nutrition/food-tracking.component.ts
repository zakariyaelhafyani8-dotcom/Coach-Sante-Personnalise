import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DailyNutritionSummaryDto, NutritionGoalDto } from '../../models/gym.models';
import { FoodTrackingService } from '../../services/food-tracking.service';
import { NutritionGoalService } from '../../services/nutrition-goal.service';
import { DailyNutritionSummaryComponent } from './daily-nutrition-summary.component';
import { FoodJournalComponent } from './food-journal.component';
import { RecommendationConversionComponent } from './recommendation-conversion.component';

@Component({
  selector: 'app-food-tracking',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, DailyNutritionSummaryComponent, FoodJournalComponent, RecommendationConversionComponent],
  template: `
    <div class="container">
      <header class="header-section">
        <div><h1 class="page-title">Suivi alimentaire</h1><p class="page-subtitle">Ce que vous avez réellement consommé, séparé des recommandations.</p></div>
        <div class="header-actions"><a routerLink="/nutrition" class="btn btn-secondary">Recommandations</a><a routerLink="/nutrition/foods" class="btn btn-secondary">Catalogue</a></div>
      </header>

      <nav class="section-nav" aria-label="Food Tracking">
        <a routerLink="/nutrition/tracking" class="btn btn-secondary btn-sm">Aujourd’hui</a>
        <a routerLink="/nutrition/tracking/journal" class="btn btn-secondary btn-sm">Journal</a>
        <a routerLink="/nutrition/tracking/history" class="btn btn-secondary btn-sm">Historique</a>
        <a routerLink="/nutrition/tracking/goals" class="btn btn-secondary btn-sm">Objectifs</a>
      </nav>

      <section class="card date-card">
        <div class="date-nav">
          <button type="button" class="btn btn-secondary" (click)="moveDay(-1)" aria-label="Journée précédente">←</button>
          <label>Date<input type="date" [(ngModel)]="date" (ngModelChange)="date = $event; load()" aria-label="Date sélectionnée" /></label>
          <button type="button" class="btn btn-secondary" (click)="moveDay(1)" aria-label="Journée suivante">→</button>
          <button type="button" class="btn btn-secondary" (click)="today()">Aujourd’hui</button>
        </div>
        <small>Fuseau horaire : {{ timezone }}</small>
      </section>

      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
      <app-daily-nutrition-summary [summary]="summary()"></app-daily-nutrition-summary>
      <app-food-journal [mealDate]="date" (changed)="loadSummary()"></app-food-journal>

      <section class="card goals-strip" *ngIf="goals() as goal">
        <span>Objectifs actifs</span><strong>{{ goal.dailyCalories ?? '—' }} kcal</strong><a routerLink="/nutrition/tracking/goals">Modifier</a>
      </section>

      <section class="card recommendation-section">
        <h2>Transformer une recommandation</h2><p>Rien n’est ajouté sans confirmation.</p><app-recommendation-conversion (converted)="onConverted()"></app-recommendation-conversion>
      </section>
    </div>
  `,
  styles: [`.header-section { display:flex; justify-content:space-between; align-items:flex-start; gap:1rem; flex-wrap:wrap; } .page-title { margin:0; } .page-subtitle { color:var(--text-muted); } .header-actions,.section-nav,.date-nav { display:flex; gap:.5rem; flex-wrap:wrap; align-items:center; } .section-nav { margin-bottom:1rem; } .card { margin-bottom:1rem; } .date-card { display:flex; flex-direction:column; gap:.5rem; } .date-nav label { display:flex; flex-direction:column; gap:.25rem; } .goals-strip { display:flex; gap:1rem; align-items:center; flex-wrap:wrap; } .recommendation-section { display:flex; flex-direction:column; gap:.75rem; } .error { color:#f87171; } @media(max-width:768px){ .date-nav { display:grid; grid-template-columns:1fr; } }`]
})
export class FoodTrackingComponent implements OnInit {
  private foodTracking = inject(FoodTrackingService);
  private nutritionGoalService = inject(NutritionGoalService);

  date = localDate(new Date());
  timezone = userTimezone();
  summary = signal<DailyNutritionSummaryDto | null>(null);
  goals = signal<NutritionGoalDto | null>(null);
  error = signal<string | null>(null);

  ngOnInit(): void { this.load(); }

  load(): void { this.loadSummary(); this.loadGoals(); }

  loadSummary(): void {
    this.error.set(null);
    this.foodTracking.getDailySummary(this.date, this.timezone).subscribe({
      next: summary => this.summary.set(summary),
      error: () => this.error.set('Impossible de charger le résumé quotidien.')
    });
  }

  loadGoals(): void {
    this.nutritionGoalService.getGoals(this.timezone).subscribe({ next: goals => this.goals.set(goals), error: () => this.goals.set(null) });
  }

  moveDay(delta: number): void { const d = parseLocalDate(this.date); d.setDate(d.getDate() + delta); this.date = localDate(d); this.load(); }
  today(): void { this.date = localDate(new Date()); this.load(); }
  onConverted(): void { this.load(); }
}

function userTimezone(): string { try { return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'; } catch { return 'UTC'; } }
function localDate(date: Date): string { const y = date.getFullYear(); const m = `${date.getMonth() + 1}`.padStart(2, '0'); const d = `${date.getDate()}`.padStart(2, '0'); return `${y}-${m}-${d}`; }
function parseLocalDate(value: string): Date { const [y, m, d] = value.split('-').map(Number); return new Date(y, m - 1, d); }
