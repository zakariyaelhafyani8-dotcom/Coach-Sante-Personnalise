import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CustomFoodRequest, FoodDto, NutritionBasis, ReferenceUnit } from '../../models/gym.models';

@Component({
  selector: 'app-custom-food-form',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <form class="custom-form" (ngSubmit)="submit()">
      <h3>{{ editingId ? 'Modifier mon aliment' : 'Créer mon aliment' }}</h3>
      <div class="grid">
        <label>Nom<input required [(ngModel)]="model.name" name="name" maxlength="255" /></label>
        <label>Marque<input [(ngModel)]="model.brand" name="brand" maxlength="255" /></label>
        <label>Catégorie<input [(ngModel)]="model.category" name="category" maxlength="50" /></label>
        <label>Code-barres<input [(ngModel)]="model.barcode" name="barcode" pattern="[0-9]{8,14}" /></label>
        <label>Unité de référence
          <select [(ngModel)]="model.referenceUnit" name="referenceUnit">
            <option value="g">g</option><option value="ml">ml</option>
          </select>
        </label>
        <label>Base nutritionnelle
          <select [(ngModel)]="model.nutritionBasis" name="nutritionBasis">
            <option value="PER_100_G">Pour 100 g</option>
            <option value="PER_100_ML">Pour 100 ml</option>
            <option value="PER_SERVING">Par portion</option>
            <option value="UNKNOWN">Inconnue</option>
          </select>
        </label>
      </div>
      <label>Description<textarea [(ngModel)]="model.description" name="description" maxlength="2000"></textarea></label>

      <div class="nutrients">
        <label>Calories<input type="number" min="0" max="10000" [(ngModel)]="model.calories" name="calories" /></label>
        <label>Protéines g<input type="number" min="0" max="1000" [(ngModel)]="model.proteinG" name="proteinG" /></label>
        <label>Glucides g<input type="number" min="0" max="1000" [(ngModel)]="model.carbohydratesG" name="carbohydratesG" /></label>
        <label>Lipides g<input type="number" min="0" max="1000" [(ngModel)]="model.fatG" name="fatG" /></label>
        <label>Fibres g<input type="number" min="0" max="1000" [(ngModel)]="model.fiberG" name="fiberG" /></label>
        <label>Sucres g<input type="number" min="0" max="1000" [(ngModel)]="model.sugarG" name="sugarG" /></label>
        <label>Graisses saturées g<input type="number" min="0" max="1000" [(ngModel)]="model.saturatedFatG" name="saturatedFatG" /></label>
        <label>Sodium mg<input type="number" min="0" max="1000000" [(ngModel)]="model.sodiumMg" name="sodiumMg" /></label>
        <label>Magnésium mg<input type="number" min="0" max="1000000" [(ngModel)]="model.magnesiumMg" name="magnesiumMg" /></label>
        <label>Potassium mg<input type="number" min="0" max="1000000" [(ngModel)]="model.potassiumMg" name="potassiumMg" /></label>
      </div>

      <div class="grid">
        <label>Libellé portion<input [(ngModel)]="model.servingLabel" name="servingLabel" maxlength="255" /></label>
        <label>Quantité portion<input type="number" min="0" [(ngModel)]="model.servingAmount" name="servingAmount" /></label>
      </div>

      <div class="actions">
        <button type="button" class="btn btn-secondary" (click)="cancelled.emit()">Annuler</button>
        <button type="submit" class="btn btn-primary" [disabled]="saving || !model.name">{{ saving ? 'Sauvegarde…' : 'Sauvegarder' }}</button>
      </div>
    </form>
  `,
  styles: [`
    .custom-form { display: flex; flex-direction: column; gap: .8rem; }
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: .6rem; }
    .nutrients { display: grid; grid-template-columns: repeat(auto-fit, minmax(120px, 1fr)); gap: .6rem; }
    label { display: flex; flex-direction: column; gap: .25rem; font-size: .8rem; }
    input, select, textarea { padding: .45rem; }
    textarea { min-height: 70px; }
    .actions { display: flex; justify-content: flex-end; gap: .5rem; }
  `]
})
export class CustomFoodFormComponent {
  @Input() saving = false;
  @Output() saved = new EventEmitter<CustomFoodRequest>();
  @Output() cancelled = new EventEmitter<void>();

  editingId: number | null = null;
  model: CustomFoodRequest = emptyCustomFood();

  @Input()
  set food(value: FoodDto | null) {
    this.editingId = value?.id ?? null;
    this.model = value ? fromFood(value) : emptyCustomFood();
  }

  submit(): void {
    if (!this.model.name.trim()) return;
    this.saved.emit({ ...this.model, name: this.model.name.trim() });
  }
}

function emptyCustomFood(): CustomFoodRequest {
  return {
    name: '',
    category: 'OTHER',
    referenceUnit: 'g',
    nutritionBasis: 'UNKNOWN',
    calories: undefined,
    proteinG: undefined,
    carbohydratesG: undefined,
    fatG: undefined,
    fiberG: undefined,
    sugarG: undefined,
    saturatedFatG: undefined,
    sodiumMg: undefined,
    magnesiumMg: undefined,
    potassiumMg: undefined
  };
}

function fromFood(food: FoodDto): CustomFoodRequest {
  const per100g = food.nutritionBasis === 'PER_100_G';
  const per100ml = food.nutritionBasis === 'PER_100_ML';
  const perServing = food.nutritionBasis === 'PER_SERVING';
  return {
    name: food.name,
    description: food.description,
    brand: food.brand,
    barcode: food.barcode,
    category: food.category,
    referenceUnit: food.referenceUnit ?? 'g',
    nutritionBasis: food.nutritionBasis ?? 'UNKNOWN',
    calories: per100g ? food.caloriesPer100g : per100ml ? food.caloriesPer100ml : perServing ? food.caloriesPerServing : undefined,
    proteinG: per100g ? food.proteinPer100g : per100ml ? food.proteinPer100ml : perServing ? food.proteinPerServing : undefined,
    carbohydratesG: per100g ? food.carbohydratesPer100g : per100ml ? food.carbohydratesPer100ml : perServing ? food.carbohydratesPerServing : undefined,
    fatG: per100g ? food.fatPer100g : per100ml ? food.fatPer100ml : perServing ? food.fatPerServing : undefined,
    fiberG: per100g ? food.fiberPer100g : per100ml ? food.fiberPer100ml : perServing ? food.fiberPerServing : undefined,
    sugarG: per100g ? food.sugarPer100g : per100ml ? food.sugarPer100ml : perServing ? food.sugarPerServing : undefined,
    saturatedFatG: per100g ? food.saturatedFatPer100g : per100ml ? food.saturatedFatPer100ml : perServing ? food.saturatedFatPerServing : undefined,
    sodiumMg: per100g ? food.sodiumPer100g : per100ml ? food.sodiumPer100ml : perServing ? food.sodiumPerServing : undefined,
    magnesiumMg: per100g ? food.magnesiumPer100g : per100ml ? food.magnesiumPer100ml : perServing ? food.magnesiumPerServing : undefined,
    potassiumMg: per100g ? food.potassiumPer100g : per100ml ? food.potassiumPer100ml : perServing ? food.potassiumPerServing : undefined,
    servingLabel: food.servingLabel,
    servingAmount: food.referenceUnit === 'ml' ? food.servingMl : food.servingGrams
  };
}

export type { NutritionBasis, ReferenceUnit };
