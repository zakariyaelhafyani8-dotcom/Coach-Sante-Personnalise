import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FoodDto, ExternalFoodDto } from '../../models/gym.models';

@Component({
  selector: 'app-food-details',
  standalone: true,
  imports: [CommonModule],
  template: `
    <article class="food-details" *ngIf="food as item">
      <header>
        <div>
          <h3>{{ item.name }}</h3>
          <p *ngIf="item.brand">{{ item.brand }}</p>
        </div>
        <span class="badge">{{ sourceLabel(item) }}</span>
      </header>

      <div class="meta">
        <span *ngIf="item.category">{{ item.category }}</span>
        <span *ngIf="item.barcode">EAN/UPC {{ item.barcode }}</span>
        <span>Base {{ nutritionBasis(item) }}</span>
        <span>Référence {{ referenceUnit(item) }}</span>
        <span *ngIf="item.servingLabel || servingGrams(item)">Portion {{ item.servingLabel || '' }} {{ servingGrams(item) || '' }}</span>
      </div>

      <div class="nutrition-grid">
        <div><span>Calories</span><strong>{{ calorieValue(item) ?? '—' }}</strong></div>
        <div><span>Protéines</span><strong>{{ proteinValue(item) ?? '—' }} g</strong></div>
        <div><span>Glucides</span><strong>{{ carbValue(item) ?? '—' }} g</strong></div>
        <div><span>Lipides</span><strong>{{ fatValue(item) ?? '—' }} g</strong></div>
        <div><span>Fibres</span><strong>{{ fiberValue(item) ?? '—' }} g</strong></div>
        <div><span>Sodium</span><strong>{{ sodiumValue(item) ?? '—' }} mg</strong></div>
      </div>
      <p class="hint" *ngIf="nutritionBasis(item) === 'UNKNOWN'">Base nutritionnelle inconnue : valeurs conservées, non utilisables pour un calcul fiable.</p>

      <p *ngIf="item.description">{{ item.description }}</p>
      <a *ngIf="externalSourceUrl(item)" [href]="externalSourceUrl(item)" target="_blank" rel="noopener">Source externe</a>

      <div class="actions">
        <button *ngIf="isExternal" type="button" class="btn btn-primary" (click)="importRequested.emit(asExternal(item))">
          Confirmer l'import
        </button>
      </div>
    </article>
  `,
  styles: [`
    .food-details { display: flex; flex-direction: column; gap: .75rem; }
    header { display: flex; justify-content: space-between; gap: .75rem; align-items: flex-start; }
    h3 { margin: 0; }
    .badge { border: 1px solid var(--border-color); border-radius: 999px; padding: .15rem .55rem; font-size: .75rem; }
    .meta { display: flex; flex-wrap: wrap; gap: .5rem; color: var(--text-muted); font-size: .8rem; }
    .nutrition-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(100px, 1fr)); gap: .5rem; }
    .nutrition-grid div { border: 1px solid var(--border-color); border-radius: 8px; padding: .55rem; }
    .nutrition-grid span { display: block; font-size: .72rem; color: var(--text-muted); }
    .hint { color: var(--text-muted); font-size: .8rem; }
    .actions { margin-top: .25rem; }
  `]
})
export class FoodDetailsComponent {
  @Input() food: FoodDto | ExternalFoodDto | null = null;
  @Input() isExternal = false;
  @Output() importRequested = new EventEmitter<ExternalFoodDto>();

  asExternal(item: FoodDto | ExternalFoodDto): ExternalFoodDto {
    return item as ExternalFoodDto;
  }

  sourceLabel(item: FoodDto | ExternalFoodDto): string {
    if (this.isExternal) return `Externe · ${item.externalProvider}`;
    return ('sourceType' in item ? item.sourceType : 'INTERNAL') ?? 'INTERNAL';
  }

  nutritionBasis(item: FoodDto | ExternalFoodDto): string {
    return item.nutritionBasis ?? 'UNKNOWN';
  }

  referenceUnit(item: FoodDto | ExternalFoodDto): string {
    return item.referenceUnit ?? 'g';
  }

  servingGrams(item: FoodDto | ExternalFoodDto): number | undefined {
    return item.servingGrams;
  }

  calorieValue(item: FoodDto | ExternalFoodDto): number | undefined {
    if (this.isExternal) {
      const external = item as ExternalFoodDto;
      return external.nutrition?.kcal;
    }
    const food = item as FoodDto;
    if (food.nutritionBasis === 'PER_100_G') return food.caloriesPer100g;
    if (food.nutritionBasis === 'PER_100_ML') return food.caloriesPer100ml;
    if (food.nutritionBasis === 'PER_SERVING') return food.caloriesPerServing;
    return undefined;
  }

  proteinValue(item: FoodDto | ExternalFoodDto): number | undefined {
    if (this.isExternal) return (item as ExternalFoodDto).nutrition?.proteinG;
    const food = item as FoodDto;
    if (food.nutritionBasis === 'PER_100_G') return food.proteinPer100g;
    if (food.nutritionBasis === 'PER_100_ML') return food.proteinPer100ml;
    if (food.nutritionBasis === 'PER_SERVING') return food.proteinPerServing;
    return undefined;
  }

  carbValue(item: FoodDto | ExternalFoodDto): number | undefined {
    if (this.isExternal) return (item as ExternalFoodDto).nutrition?.carbohydratesG;
    const food = item as FoodDto;
    if (food.nutritionBasis === 'PER_100_G') return food.carbohydratesPer100g;
    if (food.nutritionBasis === 'PER_100_ML') return food.carbohydratesPer100ml;
    if (food.nutritionBasis === 'PER_SERVING') return food.carbohydratesPerServing;
    return undefined;
  }

  fatValue(item: FoodDto | ExternalFoodDto): number | undefined {
    if (this.isExternal) return (item as ExternalFoodDto).nutrition?.fatG;
    const food = item as FoodDto;
    if (food.nutritionBasis === 'PER_100_G') return food.fatPer100g;
    if (food.nutritionBasis === 'PER_100_ML') return food.fatPer100ml;
    if (food.nutritionBasis === 'PER_SERVING') return food.fatPerServing;
    return undefined;
  }

  fiberValue(item: FoodDto | ExternalFoodDto): number | undefined {
    if (this.isExternal) return (item as ExternalFoodDto).nutrition?.fiberG;
    const food = item as FoodDto;
    if (food.nutritionBasis === 'PER_100_G') return food.fiberPer100g;
    if (food.nutritionBasis === 'PER_100_ML') return food.fiberPer100ml;
    if (food.nutritionBasis === 'PER_SERVING') return food.fiberPerServing;
    return undefined;
  }

  sodiumValue(item: FoodDto | ExternalFoodDto): number | undefined {
    if (this.isExternal) return (item as ExternalFoodDto).nutrition?.sodiumMg;
    const food = item as FoodDto;
    if (food.nutritionBasis === 'PER_100_G') return food.sodiumPer100g;
    if (food.nutritionBasis === 'PER_100_ML') return food.sodiumPer100ml;
    if (food.nutritionBasis === 'PER_SERVING') return food.sodiumPerServing;
    return undefined;
  }

  externalSourceUrl(item: FoodDto | ExternalFoodDto): string | undefined {
    return 'externalSourceUrl' in item ? item.externalSourceUrl : undefined;
  }
}
