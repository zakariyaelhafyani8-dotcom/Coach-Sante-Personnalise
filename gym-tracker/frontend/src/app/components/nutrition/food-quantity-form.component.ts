import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { FoodDto, FoodEntryDto, NutritionBasis, ReferenceUnit } from '../../models/gym.models';

@Component({
  selector: 'app-food-quantity-form',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <form class="quantity-form" (ngSubmit)="submit()" novalidate>
      <div class="selected-food" *ngIf="food || entry as selected">
        <strong>{{ selected.name ?? selected.foodName }}</strong>
        <small>{{ basisLabel(selected.nutritionBasis) }} · référence {{ referenceUnit(selected) }}</small>
      </div>
      <div class="quantity-row">
        <label>Quantité
          <input name="quantity" type="number" min="0.000001" max="999999999.999999" step="0.001" required
                 [(ngModel)]="quantity" (ngModelChange)="quantityChange.emit(quantity)" aria-label="Quantité" />
        </label>
        <label>Unité
          <select name="unit" [(ngModel)]="unit" (ngModelChange)="unitChange.emit(unit)" aria-label="Unité">
            <option *ngFor="let option of unitOptions()" [value]="option.value">{{ option.label }}</option>
          </select>
        </label>
      </div>
      <p class="hint">Le backend calcule les valeurs nutritionnelles ; 100 ml n’équivaut pas à 100 g.</p>
      <div class="actions">
        <button *ngIf="allowCancel" type="button" class="btn btn-secondary" (click)="cancelled.emit()">Annuler</button>
        <button type="submit" class="btn btn-primary" [disabled]="saving || !isValid()">{{ saving ? 'Sauvegarde…' : submitLabel }}</button>
      </div>
    </form>
  `,
  styles: [`
    .quantity-form { display:flex; flex-direction:column; gap:.65rem; }
    .quantity-row { display:grid; grid-template-columns:1fr 1fr; gap:.5rem; }
    label { display:flex; flex-direction:column; gap:.25rem; font-size:.85rem; }
    .selected-food { display:flex; flex-direction:column; gap:.15rem; }.selected-food small,.hint { color:var(--text-muted); font-size:.78rem; }
    .actions { display:flex; justify-content:flex-end; gap:.5rem; }
    @media(max-width:640px){ .quantity-row { grid-template-columns:1fr; } }
  `]
})
export class FoodQuantityFormComponent implements OnChanges {
  @Input() food: FoodDto | null = null;
  @Input() entry: FoodEntryDto | null = null;
  @Input() saving = false;
  @Input() allowCancel = true;
  @Input() submitLabel = 'Ajouter';

  @Output() quantityChange = new EventEmitter<number | null>();
  @Output() unitChange = new EventEmitter<string>();
  @Output() submitted = new EventEmitter<{ quantity: number; unit: string }>();
  @Output() cancelled = new EventEmitter<void>();

  quantity: number | null = null;
  unit = 'g';

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['entry'] || changes['food']) {
      if (this.entry) { this.quantity = this.entry.quantity; this.unit = this.entry.unit; }
      else { this.quantity = null; this.unit = defaultUnit(this.food); }
    }
  }

  submit(): void {
    if (!this.isValid()) return;
    this.submitted.emit({ quantity: Number(this.quantity), unit: this.unit });
  }

  isValid(): boolean {
    const value = Number(this.quantity);
    return this.quantity !== null && this.quantity !== undefined && Number.isFinite(value) && value > 0 && value <= 999999999.999999 && !!this.unit;
  }

  unitOptions(): { value: string; label: string }[] {
    const nutritionBasis = this.food?.nutritionBasis ?? this.entry?.nutritionBasis;
    if (nutritionBasis === 'PER_SERVING') return [{ value: 'serving', label: 'portion' }];
    const referenceUnit = this.referenceUnit(this.food ?? this.entry);
    if (nutritionBasis === 'PER_100_ML' || referenceUnit === 'ml') {
      return [{ value: 'ml', label: 'ml' }, { value: 'l', label: 'L' }, { value: 'cl', label: 'cl' }, ...(this.hasServingAmount() ? [{ value: 'serving', label: 'portion' }] : [])];
    }
    if (nutritionBasis === 'PER_100_G') {
      return [{ value: 'g', label: 'g' }, { value: 'kg', label: 'kg' }, ...(this.hasServingAmount() ? [{ value: 'serving', label: 'portion' }] : [])];
    }
    return [{ value: 'g', label: 'g' }, { value: 'kg', label: 'kg' }, { value: 'ml', label: 'ml' }, { value: 'l', label: 'L' }, { value: 'cl', label: 'cl' }, { value: 'serving', label: 'portion' }];
  }

  basisLabel(basis: NutritionBasis | undefined | null): string { return basis === 'PER_100_G' ? 'pour 100 g' : basis === 'PER_100_ML' ? 'pour 100 ml' : basis === 'PER_SERVING' ? 'par portion' : 'base inconnue'; }
  referenceUnit(value: FoodDto | FoodEntryDto | null): ReferenceUnit {
    const snapshotUnit = value && 'nutritionSnapshot' in value ? value.nutritionSnapshot?.referenceUnit : null;
    const raw = this.food?.referenceUnit ?? snapshotUnit ?? 'g';
    return raw === 'ml' ? 'ml' : 'g';
  }

  private hasServingAmount(): boolean {
    const amount = this.food?.servingGrams ?? this.food?.servingMl ?? this.entry?.nutritionSnapshot?.servingAmount;
    return amount !== null && amount !== undefined && Number(amount) > 0;
  }
}

function defaultUnit(food: FoodDto | null): string {
  if (food?.nutritionBasis === 'PER_SERVING') return 'serving';
  if (food?.nutritionBasis === 'PER_100_ML' || food?.referenceUnit === 'ml') return 'ml';
  return 'g';
}
