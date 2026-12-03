import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AiService } from '../../services/ai.service';
import { NutritionService } from '../../services/nutrition.service';
import {
  FoodItem,
  MealItem,
  NutritionPlan,
  NutritionPlanRecommendation,
  NutritionRecResponse
} from '../../models/gym.models';

@Component({
  selector: 'app-nutrition',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Nutrition & Food Advisor</h1>
          <p class="page-subtitle">Browse the local food catalog, generate AI recommendations and save your plans</p>
        </div>
        <div class="flex items-center gap-2 flex-wrap">
          <a class="btn btn-secondary" routerLink="/nutrition/foods">Food Catalog</a>
          <a class="btn btn-secondary" routerLink="/nutrition/tracking">Food Tracking</a>
          <button class="btn btn-secondary" (click)="loadAll()">
            <i class="fa-solid fa-rotate"></i> Refresh
          </button>
        </div>
      </div>

      <div class="grid grid-cols-2 gap-6 top-grid">
        <div class="card recommender-card">
          <h3><i class="fa-solid fa-wand-magic-sparkles text-primary"></i> AI Food Recommender</h3>
          <p class="card-desc">The ML service adapts suggestions to your health profile and diet preference.</p>

          <div class="grid grid-cols-2 gap-3">
            <div class="form-group">
              <label class="form-label">Goal</label>
              <select class="form-control" name="goal" [(ngModel)]="goal" aria-label="Goal">
                <option value="weight_loss">Weight loss</option>
                <option value="maintenance">Maintenance</option>
                <option value="muscle_gain">Muscle gain</option>
              </select>
            </div>
            <div class="form-group">
              <label class="form-label">Diet</label>
              <select class="form-control" name="diet" [(ngModel)]="diet" aria-label="Diet">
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
            <input class="form-control" type="range" min="1" max="20" name="topN" [(ngModel)]="topN" aria-label="Number of recommendations" />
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
                <span class="kcal">{{ num(food.kcal) }} kcal</span>
                <small>{{ num(food.proteinG) }}g P · {{ num(food.carbsG) }}g C · {{ num(food.fatG) }}g F</small>
              </div>
            </div>
            <p *ngIf="foods().length === 0" class="hint">No foods found.</p>
          </div>
        </div>
      </div>

      <div class="card plan-generator-card">
        <div class="section-header">
          <h3><i class="fa-solid fa-calendar-days text-primary"></i> Recommandation personnalisée</h3>
          <span class="badge badge-equipment">1 jour / 1 semaine</span>
        </div>
        <p class="card-desc">Génère un plan équilibré à partir de votre profil, de votre objectif et de votre régime, sans recommandation de produits ou de compléments.</p>

        <div class="grid grid-cols-3 gap-3">
          <div class="form-group">
            <label class="form-label">Période</label>
            <select class="form-control" name="planType" [(ngModel)]="planType" aria-label="Plan type">
              <option value="daily">1 jour</option>
              <option value="weekly">1 semaine (7 jours)</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">Repas / jour</label>
            <select class="form-control" name="mealsPerDay" [(ngModel)]="mealsPerDay" aria-label="Meals per day">
              <option [ngValue]="3">3</option>
              <option [ngValue]="4">4</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">Objectif kcal / jour</label>
            <input class="form-control" type="number" min="1100" max="5000" step="50" name="dailyCalories"
                   [(ngModel)]="dailyCalories" placeholder="Calcul automatique" />
          </div>
        </div>

        <button class="btn btn-primary" (click)="generatePlan()" [disabled]="generatingPlan()">
          <i class="fa-solid fa-wand-magic-sparkles"></i>
          {{ generatingPlan() ? 'Génération…' : (planType === 'weekly' ? 'Générer 1 semaine' : 'Générer 1 jour') }}
        </button>

        <div *ngIf="generatedPlan() as plan" class="recommendation-result generated-plan">
          <div class="result-header">
            <strong>{{ plan.title }}</strong>
            <span class="badge badge-LEGS">{{ plan.daysCount }} jour(s)</span>
            <span class="kcal">Objectif {{ num(plan.targetDailyCalories) }} kcal/j</span>
            <span class="badge badge-equipment">Moyenne {{ round(plan.averageDailyCalories) }} kcal/j</span>
            <button class="btn btn-secondary btn-sm" (click)="saveGeneratedPlan()" [disabled]="savingGenerated()">
              <i class="fa-solid fa-bookmark"></i> {{ savingGenerated() ? 'Sauvegarde…' : 'Sauvegarder' }}
            </button>
          </div>

          <div class="macro-row generated-summary">
            <span>Protéines {{ round(plan.averageMacros?.proteinG) }} g/j</span>
            <span>Glucides {{ round(plan.averageMacros?.carbsG) }} g/j</span>
            <span>Lipides {{ round(plan.averageMacros?.fatG) }} g/j</span>
          </div>

          <div class="plan-days-grid">
            <section *ngFor="let day of plan.days" class="plan-day-card">
              <div class="plan-day-head">
                <h4>{{ day.dayName }}</h4>
                <span class="kcal">{{ round(day.totalKcal) }} kcal</span>
              </div>
              <div class="macro-row">
                <span>P {{ round(day.totalProteinG) }}g</span>
                <span>C {{ round(day.totalCarbsG) }}g</span>
                <span>F {{ round(day.totalFatG) }}g</span>
              </div>
              <div *ngFor="let meal of day.meals" class="plan-meal">
                <div class="food-result-top">
                  <strong>{{ meal.mealType }} · {{ meal.foodName }}</strong>
                  <span class="kcal">{{ round(meal.kcal) }} kcal</span>
                </div>
                <div class="macro-row">
                  <span>{{ meal.servingLabel || 'Portion' }} × {{ meal.servings || 1 }}</span>
                  <span>P {{ round(meal.proteinG) }}g</span>
                  <span>C {{ round(meal.carbsG) }}g</span>
                  <span>F {{ round(meal.fatG) }}g</span>
                </div>
              </div>
            </section>
          </div>

          <ul *ngIf="plan.assumptions?.length" class="assumptions">
            <li *ngFor="let note of plan.assumptions">{{ note }}</li>
          </ul>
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
              <span class="badge badge-BACK" *ngIf="plan.planType">{{ plan.planType }}</span>
              <span class="badge badge-LEGS" *ngIf="plan.daysCount">{{ plan.daysCount }} jour(s)</span>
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
              <span class="badge badge-equipment">J{{ meal.dayIndex || 1 }} · {{ meal.mealType }}</span>
              <span>{{ num(meal.kcal) }} kcal · {{ num(meal.proteinG) }}g P</span>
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
    .recommender-card, .catalog-card, .plans-card, .plan-generator-card { padding: 1.5rem; }
    .plan-generator-card { margin-bottom: 1.5rem; }
    .generated-plan { margin-top: 1.25rem; }
    .generated-summary { font-size: 0.8rem; margin-top: 0.25rem; }
    .plan-days-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 0.75rem; margin-top: 1rem; }
    .plan-day-card { border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 0.85rem; background: rgba(255,255,255,0.02); }
    .plan-day-head { display: flex; align-items: center; justify-content: space-between; gap: 0.5rem; margin-bottom: 0.4rem; }
    .plan-day-head h4 { color: #fff; font-size: 0.95rem; margin: 0; }
    .plan-meal { border-top: 1px solid var(--border-color); padding: 0.5rem 0; }
    .plan-meal strong { color: #fff; font-size: 0.82rem; }
    .assumptions { color: var(--text-dim); font-size: 0.75rem; margin: 0.75rem 0 0 1rem; }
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
    .pill.active { background: var(--primary); color: #03202e; border-color: var(--primary); }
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
  generatedPlan = signal<NutritionPlanRecommendation | null>(null);
  generatingPlan = signal(false);
  savingGenerated = signal(false);

  planType: 'daily' | 'weekly' = 'daily';
  mealsPerDay = 4;
  dailyCalories: number | null = null;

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

  generatePlan(): void {
    this.generatingPlan.set(true);
    this.error.set(null);
    this.nutritionService.generatePlan({
      planType: this.planType,
      goal: this.goal,
      diet: this.diet,
      mealsPerDay: this.mealsPerDay,
      dailyCalories: this.dailyCalories ?? undefined
    }).subscribe({
      next: plan => {
        this.generatedPlan.set(plan);
        this.generatingPlan.set(false);
      },
      error: err => {
        this.error.set(err?.error?.message || 'Génération du plan nutritionnel impossible.');
        this.generatingPlan.set(false);
      }
    });
  }

  saveGeneratedPlan(): void {
    const generated = this.generatedPlan();
    if (!generated) return;

    this.savingGenerated.set(true);
    const meals: MealItem[] = generated.days.flatMap(day => day.meals.map(meal => ({
      foodSlug: meal.foodSlug,
      foodName: meal.foodName,
      category: meal.category,
      mealType: meal.mealType,
      dayIndex: day.dayIndex,
      servings: meal.servings ?? 1,
      kcal: meal.kcal,
      proteinG: meal.proteinG,
      carbsG: meal.carbsG,
      fatG: meal.fatG,
      score: meal.score,
      matchedReason: meal.matchedReason
    })));

    const plan: NutritionPlan = {
      title: generated.title,
      goal: generated.goal,
      diet: generated.diet,
      dailyCalories: generated.targetDailyCalories,
      notes: `Généré par le moteur nutritionnel (${generated.planType}, ${generated.daysCount} jour(s)).`,
      planType: generated.daysCount > 1 ? 'WEEKLY' : 'DAILY',
      daysCount: generated.daysCount,
      meals
    };

    this.nutritionService.createPlan(plan).subscribe({
      next: created => {
        this.plans.update(prev => [created, ...prev]);
        this.savingGenerated.set(false);
      },
      error: err => {
        this.error.set(err?.error?.message || 'Sauvegarde du plan impossible.');
        this.savingGenerated.set(false);
      }
    });
  }

  num(value: number | undefined | null): string {
    return value === null || value === undefined ? '—' : String(value);
  }

  round(value: number | undefined | null): number {
    return Math.round((value ?? 0) * 10) / 10;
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
