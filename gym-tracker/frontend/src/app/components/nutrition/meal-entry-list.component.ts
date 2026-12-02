import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FoodEntryDto } from '../../models/gym.models';
import { FoodEntryService } from '../../services/food-entry.service';
import { MealEntryFormComponent } from './meal-entry-form.component';

@Component({
  selector: 'app-meal-entry-list',
  standalone: true,
  imports: [CommonModule, MealEntryFormComponent],
  template: `
    <section class="entry-list" aria-label="Aliments du repas">
      <div *ngIf="!entries.length" class="empty">Aucun aliment. Ajoutez-en un.</div>
      <article *ngFor="let entry of entries; trackBy: trackEntry" class="entry">
        <div class="entry-main">
          <strong>{{ entry.foodName }}</strong>
          <span>{{ format(entry.quantity) }} {{ entry.unit }} <span *ngIf="entry.originalUnit && entry.originalUnit !== entry.unit">(original {{ format(entry.originalQuantity) }} {{ entry.originalUnit }})</span></span>
        </div>
        <div class="entry-nutrients">
          <span>{{ format(entry.calories) }} kcal</span>
          <span>P {{ format(entry.proteinG) }}g</span><span>C {{ format(entry.carbohydratesG) }}g</span><span>L {{ format(entry.fatG) }}g</span><span>F {{ format(entry.fiberG) }}g</span>
        </div>
        <div class="entry-extra">Sucres {{ format(entry.sugarG) }}g · gras saturées {{ format(entry.saturatedFatG) }}g · sodium {{ format(entry.sodiumMg) }}mg</div>
        <div class="actions">
          <button type="button" class="btn btn-secondary btn-sm" (click)="editing.set(entry.id)">Modifier</button>
          <button type="button" class="btn btn-danger btn-sm" (click)="remove(entry)">Supprimer</button>
        </div>
        <app-meal-entry-form *ngIf="editing() === entry.id" [mealId]="mealId" [entry]="entry" (saved)="changed.emit(); editing.set(null)" (cancelled)="editing.set(null)"></app-meal-entry-form>
      </article>
      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
    </section>
  `,
  styles: [`
    .entry { display:flex; flex-direction:column; gap:.4rem; padding:.75rem; border:1px solid var(--border-color); border-radius:8px; margin-bottom:.5rem; }
    .entry-main { display:flex; justify-content:space-between; gap:.5rem; flex-wrap:wrap; }.entry-nutrients { display:flex; flex-wrap:wrap; gap:.65rem; font-size:.82rem; }
    .entry-extra { color:var(--text-muted); font-size:.75rem; }.actions { display:flex; gap:.5rem; }.empty { color:var(--text-muted); padding:.5rem; }.error { color:#f87171; }
  `]
})
export class MealEntryListComponent {
  private foodEntryService = inject(FoodEntryService);

  @Input() mealId!: number;
  @Input() entries: FoodEntryDto[] = [];
  @Output() changed = new EventEmitter<void>();

  editing = signal<number | null>(null);
  error = signal<string | null>(null);

  remove(entry: FoodEntryDto): void {
    if (!confirm(`Supprimer ${entry.foodName} du repas ?`)) return;
    this.foodEntryService.deleteEntry(this.mealId, entry.id).subscribe({
      next: () => this.changed.emit(),
      error: () => this.error.set('Suppression de l’aliment impossible. Réessayez.')
    });
  }

  format(value: number | null | undefined): string { return value === null || value === undefined ? '—' : `${Math.round(value * 1000) / 1000}`; }
  trackEntry(_: number, entry: FoodEntryDto): number { return entry.id; }
}
