import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FoodDto, FoodEntryDto } from '../../models/gym.models';
import { FoodEntryService } from '../../services/food-entry.service';
import { FoodSelectorComponent } from './food-selector.component';
import { FoodQuantityFormComponent } from './food-quantity-form.component';

@Component({
  selector: 'app-meal-entry-form',
  standalone: true,
  imports: [CommonModule, FoodSelectorComponent, FoodQuantityFormComponent],
  template: `
    <section class="entry-form" aria-label="Aliment consommé">
      <h3>{{ entry ? 'Modifier la quantité' : 'Ajouter un aliment' }}</h3>
      <ng-container *ngIf="!entry">
        <app-food-selector *ngIf="showSelector()" [autoSelectOnCreate]="true" (selected)="chooseFood($event)" (cancelled)="showSelector.set(false)"></app-food-selector>
        <button *ngIf="!showSelector()" type="button" class="btn btn-secondary" (click)="showSelector.set(true)">Rechercher un aliment</button>
        <div *ngIf="selectedFood" class="selected">
          <strong>{{ selectedFood.name }}</strong>
          <button type="button" class="btn btn-secondary btn-sm" (click)="selectedFood = null">Changer</button>
        </div>
      </ng-container>

      <app-food-quantity-form
        *ngIf="entry || selectedFood"
        [food]="selectedFood"
        [entry]="entry"
        [saving]="saving()"
        [submitLabel]="entry ? 'Enregistrer' : 'Ajouter'"
        (submitted)="save($event)"
        (cancelled)="cancelled.emit()">
      </app-food-quantity-form>

      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
    </section>
  `,
  styles: [`.entry-form { display:flex; flex-direction:column; gap:.75rem; } .selected { display:flex; justify-content:space-between; align-items:center; gap:.5rem; } .error { color:#f87171; }`]
})
export class MealEntryFormComponent {
  private foodEntryService = inject(FoodEntryService);

  @Input() mealId!: number;
  @Input() entry: FoodEntryDto | null = null;
  @Input() savingInput = false;

  @Output() saved = new EventEmitter<FoodEntryDto>();
  @Output() cancelled = new EventEmitter<void>();
  @Output() conflict = new EventEmitter<void>();

  showSelector = signal(false);
  selectedFood: FoodDto | null = null;
  saving = signal(false);
  error = signal<string | null>(null);

  constructor() {
    this.saving.set(this.savingInput);
  }

  chooseFood(food: FoodDto): void { this.selectedFood = food; this.showSelector.set(false); this.error.set(null); }

  save(event: { quantity: number; unit: string }): void {
    if (this.saving()) return;
    this.saving.set(true); this.error.set(null);
    const request$ = this.entry
      ? this.foodEntryService.updateEntry(this.mealId, this.entry.id, { quantity: event.quantity, unit: event.unit })
      : this.foodEntryService.addEntry(this.mealId, { foodId: this.selectedFood!.id, quantity: event.quantity, unit: event.unit });

    request$.subscribe({
      next: result => { this.saving.set(false); this.saved.emit(result); },
      error: err => { this.saving.set(false); if ((err as { status?: number })?.status === 409) this.conflict.emit(); this.error.set(errorMessage(err, this.entry ? 'Modification impossible.' : 'Ajout impossible.')); }
    });
  }
}

function errorMessage(err: unknown, fallback: string): string {
  const maybe = err as { error?: { message?: string }; message?: string };
  return maybe?.error?.message || maybe?.message || fallback;
}
