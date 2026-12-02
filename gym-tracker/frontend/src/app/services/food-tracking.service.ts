import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CreateMealRequest, DailyNutritionSummaryDto, MealLogDto, MealType, PageResponse } from '../models/gym.models';
import { MealLogService } from './meal-log.service';
import { NutritionSummaryService } from './nutrition-summary.service';

@Injectable({ providedIn: 'root' })
export class FoodTrackingService {
  private mealLogs = inject(MealLogService);
  private summary = inject(NutritionSummaryService);

  getDailySummary(date: string, timezone: string): Observable<DailyNutritionSummaryDto> {
    return this.summary.getDailySummary(date, timezone);
  }

  getMeals(date: string, mealType?: MealType | '', page = 0, size = 100): Observable<PageResponse<MealLogDto>> {
    return this.mealLogs.getMeals({ date, mealType, page, size });
  }

  createMeal(request: CreateMealRequest): Observable<MealLogDto> {
    return this.mealLogs.createMeal(request);
  }
}
