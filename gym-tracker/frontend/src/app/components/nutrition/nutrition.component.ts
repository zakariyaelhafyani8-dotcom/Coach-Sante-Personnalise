import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AiService } from '../../services/ai.service';
import { NutritionService } from '../../services/nutrition.service';
import { FoodItem, MealItem, NutritionPlan, NutritionRecResponse } from '../../models/gym.models';

@Component({
  selector: 'app-nutrition',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Nutrition & Food Advisor</h1>
          <p class="page-subtitle">Browse the local food catalog, generate AI recommendations and save your plans</p>
        </div>
        <button class="btn btn-secondary" (click)="loadAll()">
          <i class="fa-solid fa-rotate"></i> Refresh
        </button>
      </div>

      <div class="grid grid-cols-2 gap-6 top-grid">
        <div class="card recommender-card">
          <h3><i class="fa-solid fa-wand-magic-sparkles text-primary"></i> AI Food Recommender</h3>
          <p class="card-desc">The ML service adapts suggestions to your health profile and diet preference.</p>

          <div class="grid grid-cols-2 gap-3">
            <div class="form-group">
              <label class="form-label">Goal</label>
              <select class="form-control" name="goal" [(ngModel)]="goal">
                <option value="weight_loss">Weight loss</option>
                <option value="maintenance">Maintenance</option>
                <option value="muscle_gain">Muscle gain</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Diet</label>
              <select class="form-control" name="diet" [(ngModel)]="diet">
                <option value="none">None</option>
                <option value="vegetarian">Vegetarian</option>
                <option value="vegan">Vegan</option>
                <option value="halal">Halal</option>
                <option value="gluten_free">Gluten free</option>
              </select>
            </div>
          </div>

          <div class="form-group">
            <label class="form-label">Number of foods ({{ topN }})</label>
            <input class="form-control" type="range" min="1" max="20" name="topN" [(ngModel)]="topN" />
          </div>

          <button class="btn btn-primary" (click)="recommend()" [disabled]="loading()">
            <i class="fa-solid fa-utensils"></i> {{ loading() ? 'Analyzing…' : 'Recommend Foods' }}
          </button>

          <p *ngIf="error()" class="error-banner">{{ error() }}</p>

          <div *ngIf="recommendation() as rec" class="recommendation-result">
            <div class="result-header">
              <span class="badge badge-LEGS">{{ rec.goal || goal }}</span>
              <span class="badge badge-equipment" *ngIf="rec.inferred">Inferred from profile</span>
              <button class="btn btn-secondary btn-sm" (click)="savePlan()" [disabled]="saving()">
                <i class="fa-solid fa-bookmark"></i> {{ saving() ? 'Saving…' : 'Save as Plan' }}
              </button>
            </div>
            <div *ngFor="let item of rec.items" class="food-result">
              <div class="food-result-top">
                <strong>{{ textValue(item, 'name') || textValue(item, 'food_name') || 'Food' }}</strong>
                <span class="kcal">{{ pickNumber(item, ['kcal', 'calories']) }} kcal</span>
              </div>
              <div class="macro-row">
                <span><i class="fa-solid fa-drumstick-bite"></i> {{ pickNumber(item, ['proteinG', 'protein_g', 'protein']) }}g protein</span>
                <span><i class="fa-solid fa-wheat-awn"></i> {{ pickNumber(item, ['carbsG', 'carbs_g', 'carbs']) }}g carbs</span>
                <span><i class="fa-solid fa-oil-can"></i> {{ pickNumber(item, ['fatG', 'fat_g', 'fat']) }}g fat</span>
              </div>
              <small *ngIf="textValue(item, 'reason') || textValue(item, 'matched_reason')">
                {{ textValue(item, 'reason') || textValue(item, 'matched_reason') }}
              </small>
            </div>
            <p *ngIf="rec.items.length === 0" class="hint">No foods matched those filters.</p>
          </div>
        </div>

        <div class="card catalog-card">
          <h3><i class="fa-solid fa-basket-shopping text-orange"></i> Food Catalog</h3>
          <p class="card-desc">{{ foods().length }} foods available locally.</p>

          <input class="form-control" type="search" name="searchTerm" [(ngModel)]="searchTerm"
                 (ngModelChange)="loadFoods()" placeholder="Search foods…" />

          <div class="category-pills">
            <button *ngFor="let category of categories()" class="pill"
                    [class.active]="selectedCategory() === category" (click)="selectCategory(category)">
              {{ category }}
            </button>
          </div>

          <div class="food-list">
            <div *ngFor="let food of foods()" class="food-row">
              <div>
                <strong>{{ food.name }}</strong>
                <span class="badge badge-equipment" *ngIf="food.category">{{ food.category }}</span>
                <small>{{ food.servingLabel }}</small>
              </div>
              <div class="food-numbers">
                <span class="kcal">{{ food.kcal || 0 }} kcal</span>
                <small>{{ food.proteinG || 0 }}g P · {{ food.carbsG || 0 }}g C · {{ food.fatG || 0 }}g F</small>
              </div>
            </div>
            <p *ngIf="foods().length === 0" class="hint">No foods found.</p>
          </div>
        </div>
      </div>

      <div class="card plans-card">
        <div class="section-header">
          <h3><i class="fa-solid fa-list-check text-secondary"></i> Saved Nutrition Plans</h3>
          <span class="badge badge-BACK">{{ plans().length }}</span>
        </div>
        <div *ngFor="let plan of plans()" class="plan-block">
          <div class="plan-top">
            <div>
              <strong>{{ plan.title }}</strong>
              <span class="badge badge-LEGS">{{ plan.goal }}</span>
              <span class="badge badge-equipment" *ngIf="plan.diet">{{ plan.diet }}</span>
              <small *ngIf="plan.dailyCalories">≈ {{ plan.dailyCalories }} kcal/day</small>
            </div>
            <div class="flex items-center gap-2">
              <button class="btn btn-secondary btn-sm" (click)="togglePlan(plan.id!)">
                <i class="fa-solid fa-chevron-down"></i> {{ expandedPlan() === plan.id ? 'Hide' : 'Meals' }}
              </button>
              <button class="btn btn-danger btn-sm" (click)="deletePlan(plan.id!)" title="Delete plan">
                <i class="fa-solid fa-trash"></i>
              </button>
            </div>
          </div>
          <p *ngIf="plan.notes" class="plan-notes">{{ plan.notes }}</p>
          <div *ngIf="expandedPlan() === plan.id" class="meal-list">
            <div *ngFor="let meal of plan.meals" class="meal-item">
              <span>{{ meal.foodName }}</span>
              <span class="badge badge-equipment">{{ meal.mealType }}</span>
              <span>{{ meal.kcal || 0 }} kcal · {{ meal.proteinG || 0 }}g P</span>
            </div>
          </div>
        </div>
        <p *ngIf="plans().length === 0" class="hint">No saved plan yet — generate a recommendation and click “Save as Plan”.</p>
      </div>
    </div>
  `,
  styles: [`
    .header-section { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1.5rem; gap: 1rem; }
    .page-title { font-size: 2rem; color: #fff; }
    .page-subtitle { color: var(--text-muted); font-size: 0.95rem; }
    .top-grid { align-items: start; margin-bottom: 1.5rem; }
    .card h3 { font-size: 1.1rem; color: #fff; display: flex; align-items: center; gap: 0.5rem; }
    .card-desc { font-size: 0.8rem; color: var(--text-dim); margin: 0.4rem 0 1rem; }
    .recommender-card, .catalog-card, .plans-card { padding: 1.5rem; }
    .error-banner { color: #f87171; font-size: 0.8rem; margin-top: 0.75rem; }
    .recommendation-result { margin-top: 1.25rem; border-top: 1px solid var(--border-color); padding-top: 1rem; }
    .result-header { display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap; margin-bottom: 0.75rem; }
    .result-header button { margin-left: auto; }
    .food-result { background: rgba(255,255,255,0.02); border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 0.75rem 0.9rem; margin-bottom: 0.5rem; }
    .food-result-top { display: flex; justify-content: space-between; gap: 0.5rem; }
    .food-result strong { color: #fff; font-size: 0.9rem; }
    .kcal { color: #fbbf24; font-weight: 700; font-size: 0.85rem; }
    .macro-row { display: flex; gap: 1rem; flex-wrap: wrap; font-size: 0.75rem; color: var(--text-muted); margin-top: 0.35rem; }
    .food-result small { color: var(--text-dim); font-size: 0.7rem; }
    .category-pills { display: flex; flex-wrap: wrap; gap: 0.4rem; margin: 0.75rem 0; }
    .pill { background: rgba(255,255,255,0.05); border: 1px solid var(--border-color); color: var(--text-muted); border-radius: 9999px; padding: 0.3rem 0.7rem; font-size: 0.75rem; cursor: pointer; }
    .pill.active { background: var(--primary); color: #fff; border-color: var(--primary); }
    .food-list { max-height: 380px; overflow-y: auto; }
    .food-row { display: flex; justify-content: space-between; gap: 1rem; padding: 0.6rem 0; border-bottom: 1px solid var(--border-color); }
    .food-row strong { color: #fff; font-size: 0.85rem; margin-right: 0.5rem; }
    .food-row small { display: block; font-size: 0.7rem; color: var(--text-dim); }
    .food-numbers { text-align: right; flex-shrink: 0; }
    .section-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1rem; }
    .plan-block { border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 1rem; margin-bottom: 0.75rem; background: rgba(255,255,255,0.02); }
    .plan-top { display: flex; justify-content: space-between; gap: 1rem; flex-wrap: wrap; }
    .plan-top strong { color: #fff; margin-right: 0.5rem; }
    .plan-top small { color: var(--text-dim); margin-left: 0.5rem; }
    .plan-notes { font-size: 0.8rem; color: var(--text-muted); margin-top: 0.5rem; }
    .meal-list { margin-top: 0.75rem; border-top: 1px dashed var(--border-color); padding-top: 0.5rem; }
    .meal-item { display: flex; justify-content: space-between; gap: 0.75rem; font-size: 0.8rem; color: var(--text-muted); padding: 0.3rem 0; }
    .hint { color: var(--text-dim); font-size: 0.85rem; padding: 0.75rem 0; }
    @media (max-width: 1024px) { .top-grid { grid-template-columns: 1fr; } }
  `]
})
export class NutritionComponent implements OnInit {
  private aiService = inject(AiService);
  private nutritionService = inject(NutritionService);

  foods = signal<FoodItem[]>([]);
  plans = signal<NutritionPlan[]>([]);
  recommendation = signal<NutritionRecResponse | null>(null);
  selectedCategory = signal('ALL');
  expandedPlan = signal<number | null>(null);
  loading = signal(false);
  saving = signal(false);
  error = signal<string | null>(null);

  searchTerm = '';
  goal = 'maintenance';
  diet = 'none';
  topN = 5;

  categories = computed(() => ['ALL', ...Array.from(new Set(this.foods().map(f => f.category || 'OTHER')))]);

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loadFoods();
    this.nutritionService.getPlans().subscribe({
      next: plans => this.plans.set(plans),
      error: err => console.error('Failed to load nutrition plans', err)
    });
  }

  loadFoods(): void {
    this.nutritionService.getFoods(this.selectedCategory(), this.searchTerm).subscribe({
      next: foods => this.foods.set(foods),
      error: err => console.error('Failed to load foods', err)
    });
  }

  selectCategory(category: string): void {
    this.selectedCategory.set(category);
    this.loadFoods();
  }

  recommend(): void {
    this.loading.set(true);
    this.error.set(null);
    this.aiService.recommendNutrition({ goal: this.goal, diet: this.diet, topN: this.topN }).subscribe({
      next: rec => {
        this.recommendation.set(rec);
        this.loading.set(false);
      },
      error: err => {
        this.error.set(err?.error?.message || 'Nutrition recommendation failed.');
        this.loading.set(false);
      }
    });
  }

  savePlan(): void {
    const rec = this.recommendation();
    if (!rec) return;
    this.saving.set(true);

    const meals: MealItem[] = rec.items.map(item => ({
      foodSlug: this.textValue(item, 'slug'),
      foodName: this.textValue(item, 'name') || this.textValue(item, 'food_name') || 'Recommended food',
      category: this.textValue(item, 'category'),
      mealType: 'SNACK',
      servings: 1,
      kcal: this.pickNumber(item, ['kcal', 'calories']),
      proteinG: this.pickNumber(item, ['proteinG', 'protein_g', 'protein']),
      carbsG: this.pickNumber(item, ['carbsG', 'carbs_g', 'carbs']),
      fatG: this.pickNumber(item, ['fatG', 'fat_g', 'fat']),
      matchedReason: this.textValue(item, 'reason') || this.textValue(item, 'matched_reason')
    }));

    const plan: NutritionPlan = {
      title: `AI Plan · ${this.goal} · ${this.diet}`,
      goal: this.goal,
      diet: this.diet,
      dailyCalories: Math.round(meals.reduce((sum, meal) => sum + (meal.kcal || 0), 0)),
      notes: `Generated by the nutrition recommender (${rec.count ?? meals.length} foods).`,
      meals
    };

    this.nutritionService.createPlan(plan).subscribe({
      next: created => {
        this.plans.update(prev => [created, ...prev]);
        this.saving.set(false);
      },
      error: err => {
        this.error.set(err?.error?.message || 'Could not save the plan.');
        this.saving.set(false);
      }
    });
  }

  deletePlan(id: number): void {
    if (!confirm('Delete this nutrition plan?')) return;
    this.nutritionService.deletePlan(id).subscribe({
      next: () => {
        this.plans.update(prev => prev.filter(plan => plan.id !== id));
        if (this.expandedPlan() === id) this.expandedPlan.set(null);
      },
      error: err => console.error('Failed to delete plan', err)
    });
  }

  togglePlan(id: number): void {
    this.expandedPlan.update(current => current === id ? null : id);
  }

  textValue(item: Record<string, unknown>, key: string): string {
    const value = item[key];
    return value === undefined || value === null ? '' : String(value);
  }

  pickNumber(item: Record<string, unknown>, keys: string[]): number {
    for (const key of keys) {
      const value = item[key];
      if (typeof value === 'number') return value;
      if (value !== undefined && value !== null && value !== '' && !isNaN(Number(value))) return Number(value);
    }
    return 0;
  }
}
