import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MealLogDto } from '../../models/gym.models';

@Component({
  selector: 'app-meal-card',
  standalone: true,
  imports: [CommonModule],
  template: `
    <article class="meal-card" [attr.aria-label]="'Meal ' + meal.mealType">
      <header>
        <button type="button" class="title-btn" (click)="opened.emit(meal)">{{ typeLabel(meal.mealType) }}</button>
        <span *ngIf="meal.mealTime">{{ meal.mealTime }}</span>
      </header>
      <p *ngIf="meal.notes" class="notes">{{ meal.notes }}</p>
      <div class="stats">
        <span>{{ meal.entries.length }} food item(s)</span><span>{{ value(meal.totals.calories) }} kcal</span><span *ngIf="hasPartial(meal)">partial data</span>
      </div>
      <footer>
        <button type="button" class="btn btn-secondary btn-sm" (click)="edit.emit(meal)">Edit</button>
        <button type="button" class="btn btn-danger btn-sm" (click)="remove.emit(meal)">Delete</button>
      </footer>
    </article>
  `,
  styles: [`.meal-card { display:flex; flex-direction:column; gap:.5rem; padding:.85rem; border:1px solid var(--border-color); border-radius:10px; } header { display:flex; justify-content:space-between; gap:.5rem; } .title-btn { background:none; border:none; color:var(--primary); font-weight:700; cursor:pointer; padding:0; } .stats { display:flex; flex-wrap:wrap; gap:.6rem; font-size:.82rem; } footer { display:flex; gap:.5rem; } .notes { color:var(--text-muted); }`]
})
export class MealCardComponent {
  @Input() meal!: MealLogDto;
  @Output() opened = new EventEmitter<MealLogDto>();
  @Output() edit = new EventEmitter<MealLogDto>();
  @Output() remove = new EventEmitter<MealLogDto>();

  typeLabel(type: string): string { return ({ BREAKFAST: 'Breakfast', LUNCH: 'Lunch', DINNER: 'Dinner', SNACK: 'Snack' })[type] ?? type; }
  value(value: number | null | undefined): string { return value === null || value === undefined ? '—' : `${Math.round(value * 100) / 100}`; }
  hasPartial(meal: MealLogDto): boolean { return meal.entries.some(e => e.calories === null || e.proteinG === null || e.carbohydratesG === null || e.fatG === null || e.fiberG === null); }
}
