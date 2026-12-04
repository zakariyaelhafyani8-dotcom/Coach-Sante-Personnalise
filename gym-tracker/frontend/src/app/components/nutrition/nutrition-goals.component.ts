import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NutritionGoalDto, UpdateNutritionGoalRequest } from '../../models/gym.models';
import { NutritionGoalService } from '../../services/nutrition-goal.service';
import { inject, signal } from '@angular/core';

@Component({
  selector: 'app-nutrition-goal-form',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <form class="goal-form" (ngSubmit)="save()" novalidate>
      <div class="form-grid">
        <label class="form-group">
          <span class="form-label">Daily calories (kcal)</span>
          <input class="form-control" name="dailyCalories" type="number" min="0" [(ngModel)]="model.dailyCalories" placeholder="—" />
        </label>
        <label class="form-group">
          <span class="form-label">Protein (g)</span>
          <input class="form-control" name="proteinGoal" type="number" min="0" [(ngModel)]="model.proteinGoal" placeholder="—" />
        </label>
        <label class="form-group">
          <span class="form-label">Carbs (g)</span>
          <input class="form-control" name="carbohydrateGoal" type="number" min="0" [(ngModel)]="model.carbohydrateGoal" placeholder="—" />
        </label>
        <label class="form-group">
          <span class="form-label">Fat (g)</span>
          <input class="form-control" name="fatGoal" type="number" min="0" [(ngModel)]="model.fatGoal" placeholder="—" />
        </label>
        <label class="form-group">
          <span class="form-label">Fiber (g)</span>
          <input class="form-control" name="fiberGoal" type="number" min="0" [(ngModel)]="model.fiberGoal" placeholder="—" />
        </label>
        <label class="form-group">
          <span class="form-label">Effective date</span>
          <input class="form-control" name="effectiveFrom" type="date" [(ngModel)]="model.effectiveFrom" />
        </label>
      </div>
      <p *ngIf="error()" class="error-banner" role="alert">{{ error() }}</p>
      <div class="actions">
        <button type="button" class="btn btn-secondary" (click)="cancelled.emit()">Cancel</button>
        <button class="btn btn-primary" type="submit" [disabled]="saving()">{{ saving() ? 'Saving…' : 'Save goals' }}</button>
      </div>
    </form>
  `,
  styles: [`
    .goal-form { display: flex; flex-direction: column; gap: 1rem; }
    .form-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 1rem; }
    .form-group { margin-bottom: 0; }
    .actions { display: flex; justify-content: flex-end; gap: 0.6rem; flex-wrap: wrap; }
  `]
})
export class NutritionGoalFormComponent implements OnChanges {
  private nutritionGoalService = inject(NutritionGoalService);

  @Input() goal: NutritionGoalDto | null = null;
  @Output() saved = new EventEmitter<NutritionGoalDto>();
  @Output() cancelled = new EventEmitter<void>();

  model: UpdateNutritionGoalRequest = {};
  saving = signal(false);
  error = signal<string | null>(null);

  ngOnChanges(changes: SimpleChanges): void { if (changes['goal']) this.reset(); }

  private reset(): void {
    this.model = {
      dailyCalories: this.goal?.dailyCalories ?? undefined,
      proteinGoal: this.goal?.proteinGoal ?? undefined,
      carbohydrateGoal: this.goal?.carbohydrateGoal ?? undefined,
      fatGoal: this.goal?.fatGoal ?? undefined,
      fiberGoal: this.goal?.fiberGoal ?? undefined,
      effectiveFrom: this.goal?.effectiveFrom ?? undefined
    };
  }

  save(): void {
    if (this.saving()) return;
    this.saving.set(true); this.error.set(null);
    const request = sanitizeNumbers(this.model);
    this.nutritionGoalService.updateGoals(request).subscribe({
      next: result => { this.saving.set(false); this.saved.emit(result); },
      error: err => { this.saving.set(false); this.error.set((err as { error?: { message?: string } })?.error?.message || 'Unable to save goals.'); }
    });
  }
}

@Component({
  selector: 'app-nutrition-goals',
  standalone: true,
  imports: [CommonModule, NutritionGoalFormComponent],
  template: `
    <div class="container goals-page">
      <header class="header-section">
        <div>
          <span class="eyebrow">Nutrition</span>
          <h1 class="page-title">Nutrition Goals</h1>
          <p class="page-subtitle">Unknown values remain displayed as unknown, never as zero.</p>
        </div>
      </header>

      <section class="card goal-summary" *ngIf="goal() as current">
        <div class="summary-head">
          <div>
            <span class="badge badge-success"><i class="fa-solid fa-circle-check"></i> Active goal</span>
            <p class="summary-date">Since {{ current.effectiveFrom || 'unknown date' }}</p>
          </div>
        </div>
        <div class="goal-grid">
          <div class="goal-tile featured">
            <span class="tile-label">Calories</span>
            <strong>{{ current.dailyCalories ?? '—' }}<small> kcal</small></strong>
          </div>
          <div class="goal-tile"><span class="tile-label">Protein</span><strong>{{ current.proteinGoal ?? '—' }}<small> g</small></strong></div>
          <div class="goal-tile"><span class="tile-label">Carbs</span><strong>{{ current.carbohydrateGoal ?? '—' }}<small> g</small></strong></div>
          <div class="goal-tile"><span class="tile-label">Fat</span><strong>{{ current.fatGoal ?? '—' }}<small> g</small></strong></div>
          <div class="goal-tile"><span class="tile-label">Fiber</span><strong>{{ current.fiberGoal ?? '—' }}<small> g</small></strong></div>
        </div>
      </section>

      <section class="card" *ngIf="!goal()">
        <div class="empty-inline">
          <i class="fa-solid fa-bullseye"></i>
          <div>
            <strong>No goals configured</strong>
            <p>Fill in the known fields to set your nutrition goals.</p>
          </div>
        </div>
      </section>

      <p *ngIf="error()" class="error-banner" role="alert">{{ error() }}</p>

      <section class="card form-card">
        <div class="section-header">
          <h2>{{ goal() ? 'Update goals' : 'Set my goals' }}</h2>
        </div>
        <app-nutrition-goal-form [goal]="goal()" (saved)="onSaved($event)"></app-nutrition-goal-form>
      </section>
    </div>
  `,
  styles: [`
    .goals-page { max-width: 960px; display: flex; flex-direction: column; gap: 1.25rem; }
    .goal-summary { display: flex; flex-direction: column; gap: 1.25rem; }
    .summary-head { display: flex; justify-content: space-between; align-items: flex-start; }
    .summary-date { color: var(--text-muted); font-size: var(--fs-xs); margin-top: 0.4rem; }
    .goal-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 0.85rem; }
    .goal-tile {
      display: flex; flex-direction: column; gap: 0.3rem;
      padding: 0.9rem 1rem; border-radius: var(--radius-md);
      border: 1px solid var(--border-color); background: rgba(148, 163, 184, 0.04);
    }
    .goal-tile.featured { background: rgba(56, 189, 248, 0.09); border-color: rgba(56, 189, 248, 0.28); }
    .tile-label { font-size: var(--fs-2xs); font-weight: 700; text-transform: uppercase; letter-spacing: 0.06em; color: var(--text-muted); }
    .goal-tile strong { font-family: var(--font-heading); font-size: 1.5rem; font-weight: 700; color: var(--text-primary); font-variant-numeric: tabular-nums; }
    .goal-tile small { font-size: 0.75rem; color: var(--text-secondary); font-weight: 500; }
    .empty-inline { display: flex; gap: 0.9rem; align-items: center; color: var(--text-muted); }
    .empty-inline i { font-size: 1.4rem; color: var(--primary); }
    .empty-inline strong { color: var(--text-primary); }
    .form-card { padding: 1.5rem; }
  `]
})
export class NutritionGoalsComponent implements OnChanges {
  private nutritionGoalService = inject(NutritionGoalService);
  goal = signal<NutritionGoalDto | null>(null);
  error = signal<string | null>(null);
  timezone = userTimezone();

  ngOnChanges(): void { this.reload(); }
  ngOnInit(): void { this.reload(); }

  reload(): void { this.nutritionGoalService.getGoals(this.timezone).subscribe({ next: goal => this.goal.set(goal), error: () => { this.goal.set(null); this.error.set('Unable to load goals.'); } }); }
  onSaved(goal: NutritionGoalDto): void { this.goal.set(goal); this.error.set(null); }
}

function sanitizeNumbers(request: UpdateNutritionGoalRequest): UpdateNutritionGoalRequest {
  return Object.fromEntries(Object.entries(request).map(([key, value]) => [key, value === null || value === undefined || value === '' ? undefined : typeof value === 'number' && Number.isFinite(value) ? value : key === 'effectiveFrom' ? value : undefined])) as UpdateNutritionGoalRequest;
}
function userTimezone(): string { try { return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'; } catch { return 'UTC'; } }
