import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CreateMealRequest, MealLogDto, MealType, UpdateMealRequest } from '../../models/gym.models';
import { MealLogService } from '../../services/meal-log.service';
import { inject, signal } from '@angular/core';

@Component({
  selector: 'app-meal-form',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <form class="meal-form" (ngSubmit)="save()" novalidate>
      <h3>{{ editing ? 'Modifier le repas' : 'Nouveau repas' }}</h3>
      <label>Type
        <select name="mealType" [(ngModel)]="mealType" required aria-label="Type de repas">
          <option [ngValue]="MealType.BREAKFAST">Petit-déjeuner</option><option [ngValue]="MealType.LUNCH">Déjeuner</option>
          <option [ngValue]="MealType.DINNER">Dîner</option><option [ngValue]="MealType.SNACK">Collation</option>
        </select>
      </label>
      <label>Date<input name="mealDate" type="date" [(ngModel)]="mealDate" required aria-label="Date du repas" /></label>
      <label>Heure<input name="mealTime" type="time" [(ngModel)]="mealTime" aria-label="Heure du repas" /></label>
      <label>Notes<textarea name="notes" [(ngModel)]="notes" maxlength="10000" aria-label="Notes du repas"></textarea></label>
      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
      <div class="actions">
        <button type="button" class="btn btn-secondary" (click)="cancelled.emit()">Annuler</button>
        <button type="submit" class="btn btn-primary" [disabled]="saving() || !mealType || !mealDate">{{ saving() ? 'Sauvegarde…' : (editing ? 'Enregistrer' : 'Créer le repas') }}</button>
      </div>
    </form>
  `,
  styles: [`.meal-form { display:flex; flex-direction:column; gap:.65rem; } label { display:flex; flex-direction:column; gap:.25rem; } .actions { display:flex; justify-content:flex-end; gap:.5rem; } .error { color:#f87171; }`]
})
export class MealFormComponent implements OnChanges {
  private mealLogService = inject(MealLogService);

  @Input() meal: MealLogDto | null = null;
  @Input() initialMealType: MealType = MealType.BREAKFAST;
  @Input() initialMealDate = '';
  @Input() mealId?: number;

  @Output() saved = new EventEmitter<MealLogDto>();
  @Output() cancelled = new EventEmitter<void>();
  @Output() conflict = new EventEmitter<void>();

  MealType = MealType;
  editing = false;
  mealType: MealType = MealType.BREAKFAST;
  mealDate = '';
  mealTime = '';
  notes = '';
  saving = signal(false);
  error = signal<string | null>(null);

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['meal'] || changes['initialMealType'] || changes['initialMealDate']) this.reset();
  }

  private reset(): void {
    this.editing = !!this.meal;
    this.mealType = this.meal?.mealType ?? this.initialMealType;
    this.mealDate = this.meal?.mealDate ?? this.initialMealDate;
    this.mealTime = this.meal?.mealTime?.slice(0, 5) ?? '';
    this.notes = this.meal?.notes ?? '';
    this.saving.set(false); this.error.set(null);
  }

  save(): void {
    if (this.saving() || !this.mealType || !this.mealDate) return;
    this.saving.set(true); this.error.set(null);
    const mealTime = this.mealTime ? `${this.mealTime}:00`.slice(0, 8) : null;
    if (this.editing && (this.mealId ?? this.meal?.id) != null) {
      const request: UpdateMealRequest = { mealType: this.mealType, mealDate: this.mealDate, mealTime, notes: this.notes || null };
      this.mealLogService.updateMeal(this.mealId ?? this.meal!.id, request).subscribe({
        next: result => { this.saving.set(false); this.saved.emit(result); },
        error: err => this.fail(err, 'Modification du repas impossible.')
      });
    } else {
      const request: CreateMealRequest = { mealType: this.mealType, mealDate: this.mealDate, mealTime, notes: this.notes || null, entries: [] };
      this.mealLogService.createMeal(request).subscribe({
        next: result => { this.saving.set(false); this.saved.emit(result); },
        error: err => this.fail(err, 'Création du repas impossible.')
      });
    }
  }

  private fail(err: unknown, fallback: string): void {
    this.saving.set(false);
    if ((err as { status?: number })?.status === 409) this.conflict.emit();
    this.error.set((err as { error?: { message?: string } })?.error?.message || fallback);
  }
}
