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
      <label>Calories quotidiennes<input name="dailyCalories" type="number" min="0" [(ngModel)]="model.dailyCalories" /></label>
      <label>Protéines g<input name="proteinGoal" type="number" min="0" [(ngModel)]="model.proteinGoal" /></label>
      <label>Glucides g<input name="carbohydrateGoal" type="number" min="0" [(ngModel)]="model.carbohydrateGoal" /></label>
      <label>Lipides g<input name="fatGoal" type="number" min="0" [(ngModel)]="model.fatGoal" /></label>
      <label>Fibres g<input name="fiberGoal" type="number" min="0" [(ngModel)]="model.fiberGoal" /></label>
      <label>Date d’effet<input name="effectiveFrom" type="date" [(ngModel)]="model.effectiveFrom" /></label>
      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
      <div class="actions"><button type="button" class="btn btn-secondary" (click)="cancelled.emit()">Annuler</button><button class="btn btn-primary" type="submit" [disabled]="saving()">{{ saving() ? 'Sauvegarde…' : 'Enregistrer' }}</button></div>
    </form>
  `,
  styles: [`.goal-form { display:grid; gap:.65rem; } label { display:flex; flex-direction:column; gap:.25rem; } .actions { display:flex; justify-content:flex-end; gap:.5rem; } .error { color:#f87171; }`]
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
      error: err => { this.saving.set(false); this.error.set((err as { error?: { message?: string } })?.error?.message || 'Sauvegarde des objectifs impossible.'); }
    });
  }
}

@Component({
  selector: 'app-nutrition-goals',
  standalone: true,
  imports: [CommonModule, NutritionGoalFormComponent],
  template: `
    <div class="container">
      <h1>Objectifs nutritionnels</h1><p>Valeurs inconnues affichées comme inconnues, jamais zéro.</p>
      <app-nutrition-goal-form [goal]="goal()" (saved)="onSaved($event)"></app-nutrition-goal-form>
      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
      <div *ngIf="goal() as current" class="current">
        <span>Objectif actif</span><span>{{ current.dailyCalories ?? '—' }} kcal</span><span>P {{ current.proteinGoal ?? '—' }}g</span>
        <span>C {{ current.carbohydrateGoal ?? '—' }}g</span><span>L {{ current.fatGoal ?? '—' }}g</span><span>F {{ current.fiberGoal ?? '—' }}g</span><span>{{ current.effectiveFrom || 'date inconnue' }}</span>
      </div>
      <p *ngIf="!goal()">Aucun objectif configuré. Renseignez les champs connus.</p>
    </div>
  `,
  styles: [`.container { max-width:720px; margin:0 auto; padding:1.5rem; } .current { display:flex; flex-wrap:wrap; gap:.75rem; margin-top:1rem; padding:1rem; border:1px solid var(--border-color); border-radius:8px; } .error { color:#f87171; }`]
})
export class NutritionGoalsComponent implements OnChanges {
  private nutritionGoalService = inject(NutritionGoalService);
  goal = signal<NutritionGoalDto | null>(null);
  error = signal<string | null>(null);
  timezone = userTimezone();

  ngOnChanges(): void { this.reload(); }
  ngOnInit(): void { this.reload(); }

  reload(): void { this.nutritionGoalService.getGoals(this.timezone).subscribe({ next: goal => this.goal.set(goal), error: () => { this.goal.set(null); this.error.set('Impossible de charger les objectifs.'); } }); }
  onSaved(goal: NutritionGoalDto): void { this.goal.set(goal); this.error.set(null); }
}

function sanitizeNumbers(request: UpdateNutritionGoalRequest): UpdateNutritionGoalRequest {
  return Object.fromEntries(Object.entries(request).map(([key, value]) => [key, value === null || value === undefined || value === '' ? undefined : typeof value === 'number' && Number.isFinite(value) ? value : key === 'effectiveFrom' ? value : undefined])) as UpdateNutritionGoalRequest;
}
function userTimezone(): string { try { return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'; } catch { return 'UTC'; } }
