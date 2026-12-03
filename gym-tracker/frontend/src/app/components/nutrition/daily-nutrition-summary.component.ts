import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DailyNutritionSummaryDto } from '../../models/gym.models';

@Component({
  selector: 'app-calorie-progress',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="progress-block" role="group" aria-label="Progression calorique">
      <div class="progress-label"><span>Calories</span><strong>{{ value(consumed) }} / {{ value(target) }} kcal</strong></div>
      <div class="bar" role="progressbar" aria-label="Progression calorique" [attr.aria-valuenow]="percent" aria-valuemin="0" aria-valuemax="100"><span [style.width.%]="percent"></span></div>
      <small>{{ remaining === null || remaining === undefined ? 'Restant inconnu' : value(remaining) + ' kcal restantes' }}</small>
    </div>
  `,
  styles: [`.progress-block { display:flex; flex-direction:column; gap:.35rem; } .progress-label { display:flex; justify-content:space-between; } .bar { height:8px; border-radius:999px; background:rgba(255,255,255,.1); overflow:hidden; } .bar span { display:block; height:100%; background:var(--primary); }`]
})
export class CalorieProgressComponent {
  @Input() consumed?: number | null;
  @Input() target?: number | null;
  @Input() remaining?: number | null;

  get percent(): number { return progress(this.consumed, this.target); }
  value(value: number | null | undefined): string { return value === null || value === undefined ? '—' : `${Math.round(value * 10) / 10}`; }
}

@Component({
  selector: 'app-macro-progress',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="macro" role="group" [attr.aria-label]="label + ' progression'">
      <span>{{ label }}</span><strong>{{ value(consumed) }} / {{ value(target) }}{{ unit }}</strong>
      <div class="bar"><span [style.width.%]="progress"></span></div>
    </div>
  `,
  styles: [`.macro { display:flex; flex-direction:column; gap:.25rem; font-size:.85rem; } .macro strong { font-weight:600; } .bar { height:5px; background:rgba(255,255,255,.1); border-radius:999px; overflow:hidden; } .bar span { display:block; height:100%; background:var(--secondary); }`]
})
export class MacroProgressComponent {
  @Input() label = '';
  @Input() consumed?: number | null;
  @Input() target?: number | null;
  @Input() unit = 'g';
  get progress(): number { return progress(this.consumed, this.target); }
  value(value: number | null | undefined): string { return value === null || value === undefined ? '—' : `${Math.round(value * 10) / 10}`; }
}

@Component({
  selector: 'app-daily-nutrition-summary',
  standalone: true,
  imports: [CommonModule, CalorieProgressComponent, MacroProgressComponent],
  template: `
    <section class="card summary" aria-label="Résumé nutritionnel quotidien">
      <app-calorie-progress *ngIf="summary" [consumed]="summary.calories.consumed" [target]="summary.calories.target" [remaining]="summary.calories.remaining"></app-calorie-progress>
      <div class="macros" *ngIf="summary">
        <app-macro-progress label="Protéines" [consumed]="summary.proteinG.consumed" [target]="summary.proteinG.target"></app-macro-progress>
        <app-macro-progress label="Glucides" [consumed]="summary.carbohydratesG.consumed" [target]="summary.carbohydratesG.target"></app-macro-progress>
        <app-macro-progress label="Lipides" [consumed]="summary.fatG.consumed" [target]="summary.fatG.target"></app-macro-progress>
        <app-macro-progress label="Fibres" [consumed]="summary.fiberG.consumed" [target]="summary.fiberG.target"></app-macro-progress>
      </div>
      <div class="meta" *ngIf="summary"><span>{{ summary.mealCount }} repas</span><span>{{ summary.entryCount }} aliment(s)</span><span *ngIf="summary.hasPartialNutritionData">données nutritionnelles partielles</span></div>
      <p *ngIf="!summary" class="empty">Aucune donnée. Ajoutez un repas pour commencer.</p>
    </section>
  `,
  styles: [`.summary { display:flex; flex-direction:column; gap:1rem; } .macros { display:grid; grid-template-columns:repeat(auto-fit,minmax(130px,1fr)); gap:.75rem; } .meta { display:flex; flex-wrap:wrap; gap:.75rem; color:var(--text-muted); font-size:.82rem; } .empty { color:var(--text-muted); }`]
})
export class DailyNutritionSummaryComponent {
  @Input() summary: DailyNutritionSummaryDto | null = null;
}

function progress(consumed: number | null | undefined, target: number | null | undefined): number {
  if (consumed === null || consumed === undefined || target === null || target === undefined || target <= 0) return 0;
  return Math.max(0, Math.min(100, Math.round((consumed / target) * 100)));
}
