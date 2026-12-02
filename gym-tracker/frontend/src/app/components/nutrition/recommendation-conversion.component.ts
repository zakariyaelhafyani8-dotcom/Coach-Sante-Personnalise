import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { FoodDto, MealFromRecommendationRequest, MealLogDto, MealType, NutritionPlan } from '../../models/gym.models';
import { NutritionService } from '../../services/nutrition.service';
import { RecommendationConversionService } from '../../services/recommendation-conversion.service';
import { FoodCatalogService } from '../../services/food-catalog.service';

@Component({
  selector: 'app-recommendation-conversion',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <section class="conversion" aria-label="Convertir une recommandation en repas réel">
      <label>Plan<select [(ngModel)]="planId" (ngModelChange)="planId = $event; selectedMealId = null"><option [ngValue]="null">Choisir un plan</option><option *ngFor="let plan of plans()" [ngValue]="plan.id">{{ plan.title }}</option></select></label>
      <label>Repas recommandé<select [(ngModel)]="selectedMealId" (ngModelChange)="selectedMealId = $event; matchFood()" [disabled]="!selectedPlan"><option [ngValue]="null">Choisir un élément</option><option *ngFor="let meal of recommendationMeals(); trackBy: trackMeal" [ngValue]="meal.id">{{ meal.mealType || 'Repas' }} · {{ meal.foodName }} · jour {{ meal.dayIndex || 1 }}</option></select></label>

      <ng-container *ngIf="selectedMeal as meal">
        <p>{{ meal.foodName }} <span *ngIf="meal.servings">· {{ meal.servings }} portion(s) recommandée(s)</span></p>
        <label>Aliment catalogue<select [(ngModel)]="foodId" (ngModelChange)="foodId = $event"><option [ngValue]="null">Choisir explicitement l’aliment</option><option *ngFor="let food of candidateFoods()" [ngValue]="food.id">{{ food.name }} · {{ food.sourceType }}</option></select></label>
        <label>Type<select [(ngModel)]="mealType"><option [ngValue]="MealType.BREAKFAST">Petit-déjeuner</option><option [ngValue]="MealType.LUNCH">Déjeuner</option><option [ngValue]="MealType.DINNER">Dîner</option><option [ngValue]="MealType.SNACK">Collation</option></select></label>
        <label>Date<input type="date" [(ngModel)]="mealDate" /></label><label>Heure<input type="time" [(ngModel)]="mealTime" /></label>
        <label>Quantité réelle<input type="number" min="0.000001" step="0.001" [(ngModel)]="quantity" /></label><label>Unité<select [(ngModel)]="unit"><option value="g">g</option><option value="kg">kg</option><option value="ml">ml</option><option value="l">L</option><option value="cl">cl</option><option value="serving">portion</option></select></label>
        <p class="hint">Aucune quantité n’est inventée. Les informations du plan recommandé ne remplacent pas les données nutritionnelles du catalogue.</p>
      </ng-container>

      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
      <div class="confirm" *ngIf="selectedMeal">
        <label><input type="checkbox" [(ngModel)]="confirmed" /> Je confirme avoir réellement consommé ce repas.</label>
        <button type="button" class="btn btn-primary" [disabled]="!canConvert() || saving()" (click)="convert()">{{ saving() ? 'Conversion…' : 'Confirmer et enregistrer comme repas réel' }}</button>
      </div>
    </section>
  `,
  styles: [`.conversion { display:flex; flex-direction:column; gap:.65rem; } label { display:flex; flex-direction:column; gap:.25rem; } .confirm { display:flex; flex-direction:column; gap:.5rem; } .hint { color:var(--text-muted); font-size:.78rem; } .error { color:#f87171; }`]
})
export class RecommendationConversionComponent {
  private nutritionService = inject(NutritionService);
  private conversionService = inject(RecommendationConversionService);
  private foodCatalogService = inject(FoodCatalogService);

  @Input() mealType: MealType = MealType.LUNCH;
  @Output() converted = new EventEmitter<MealLogDto>();

  MealType = MealType;
  plans = signal<NutritionPlan[]>([]);
  planId: number | null = null;
  selectedMealId: number | null = null;
  selectedMeal: { id?: number; foodSlug?: string; foodName: string; mealType?: string; dayIndex?: number; servings?: number } | null = null;
  candidateFoods = signal<FoodDto[]>([]);
  foodId: number | null = null;
  quantity: number | null = null;
  unit = 'g';
  mealDate = localDate(new Date());
  mealTime = '';
  confirmed = false;
  saving = signal(false);
  error = signal<string | null>(null);

  constructor() {
    this.mealType = MealType.LUNCH;
    this.nutritionService.getPlans().subscribe({ next: plans => this.plans.set(plans), error: () => this.plans.set([]) });
  }

  get selectedPlan(): NutritionPlan | null { return this.plans().find(plan => plan.id === this.planId) ?? null; }
  recommendationMeals(): { id?: number; foodSlug?: string; foodName: string; mealType?: string; dayIndex?: number; servings?: number }[] { return this.selectedPlan?.meals ?? []; }
  trackMeal(_: number, meal: { id?: number }): number { return meal.id ?? -1; }

  matchFood(): void {
    this.selectedMeal = this.recommendationMeals().find(meal => meal.id === this.selectedMealId) ?? null;
    this.foodId = null; this.quantity = null; this.confirmed = false; this.candidateFoods.set([]);
    if (!this.selectedMeal) return;
    const query = this.selectedMeal.foodSlug || this.selectedMeal.foodName;
    this.foodCatalogService.list({ search: query, size: 50 }).subscribe({
      next: result => {
        this.candidateFoods.set(result.content);
        const match = result.content.find(food => food.slug === this.selectedMeal?.foodSlug || food.externalId === this.selectedMeal?.foodSlug || food.name.toLowerCase() === this.selectedMeal?.foodName.toLowerCase());
        this.foodId = match?.id ?? null;
      },
      error: () => this.candidateFoods.set([])
    });
  }

  canConvert(): boolean { return !!this.planId && this.selectedMealId != null && !!this.foodId && this.quantity != null && Number(this.quantity) > 0 && !!this.mealDate && this.confirmed; }

  convert(): void {
    if (!this.canConvert() || this.saving() || !this.planId || this.selectedMealId == null || !this.foodId || this.quantity == null) return;
    this.saving.set(true); this.error.set(null);
    const request: MealFromRecommendationRequest = {
      confirmed: true,
      recommendationId: this.planId,
      mealDate: this.mealDate,
      mealType: this.mealType,
      mealTime: this.mealTime ? `${this.mealTime}:00`.slice(0, 8) : null,
      entries: [{ mealItemId: this.selectedMealId, foodId: this.foodId, quantity: Number(this.quantity), unit: this.unit }]
    };
    this.conversionService.convertFromRecommendation(request).subscribe({
      next: result => { this.saving.set(false); this.confirmed = false; this.converted.emit(result); },
      error: err => { this.saving.set(false); this.error.set((err as { error?: { message?: string } })?.error?.message || 'Conversion impossible. Rien n’a été enregistré.'); }
    });
  }
}

function localDate(date: Date): string { return `${date.getFullYear()}-${`${date.getMonth() + 1}`.padStart(2, '0')}-${`${date.getDate()}`.padStart(2, '0')}`; }
