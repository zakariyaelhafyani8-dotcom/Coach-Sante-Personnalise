import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { FoodTrackingComponent } from './food-tracking.component';
import { FoodTrackingService } from '../../services/food-tracking.service';
import { NutritionGoalService } from '../../services/nutrition-goal.service';
import { NutritionService } from '../../services/nutrition.service';
import { RecommendationConversionService } from '../../services/recommendation-conversion.service';
import { FoodCatalogService } from '../../services/food-catalog.service';
import { MealLogService } from '../../services/meal-log.service';

describe('FoodTrackingComponent', () => {
  let fixture: ComponentFixture<FoodTrackingComponent>;
  let foodTracking: { getDailySummary: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    foodTracking = { getDailySummary: vi.fn().mockReturnValue(of({ date: '2026-12-01', calories: { consumed: 1850, target: 2200, remaining: 350 }, proteinG: { consumed: 110, target: 140 }, carbohydratesG: { consumed: 190, target: 250 }, fatG: { consumed: 55, target: 70 }, fiberG: { consumed: 22, target: 30 }, mealCount: 3, entryCount: 7, hasPartialNutritionData: false })) };
    await TestBed.configureTestingModule({
      imports: [FoodTrackingComponent],
      providers: [
        provideRouter([]),
        { provide: FoodTrackingService, useValue: foodTracking },
        { provide: NutritionGoalService, useValue: { getGoals: vi.fn().mockReturnValue(of(null)) } },
        { provide: NutritionService, useValue: { getPlans: vi.fn().mockReturnValue(of([])) } },
        { provide: RecommendationConversionService, useValue: { convertFromRecommendation: vi.fn() } },
        { provide: FoodCatalogService, useValue: { list: vi.fn().mockReturnValue(of({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 })) } },
        { provide: MealLogService, useValue: { getMeals: vi.fn().mockReturnValue(of({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 })), createMeal: vi.fn(), deleteMeal: vi.fn() } }
      ]
    }).compileComponents();
    fixture = TestBed.createComponent(FoodTrackingComponent); fixture.detectChanges();
  });

  it('loads daily summary and supports date navigation', () => {
    expect(foodTracking.getDailySummary).toHaveBeenCalled();
    const component = fixture.componentInstance; const before = component.date; component.moveDay(1); expect(component.date).not.toBe(before); component.today(); expect(component.date).toBe(before);
  });
});
