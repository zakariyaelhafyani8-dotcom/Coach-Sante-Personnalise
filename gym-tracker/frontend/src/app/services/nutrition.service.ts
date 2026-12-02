import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  FoodItem,
  NutritionPlan,
  NutritionPlanGenerateRequest,
  NutritionPlanRecommendation
} from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class NutritionService {
  private http = inject(HttpClient);

  getFoods(category?: string, search?: string): Observable<FoodItem[]> {
    let params = new HttpParams();
    if (search) {
      params = params.set('search', search);
    } else if (category && category !== 'ALL') {
      params = params.set('category', category);
    }
    return this.http.get<FoodItem[]>(`${environment.apiUrl}/nutrition/foods`, { params });
  }

  getPlans(): Observable<NutritionPlan[]> {
    return this.http.get<NutritionPlan[]>(`${environment.apiUrl}/nutrition/plans`);
  }

  generatePlan(request: NutritionPlanGenerateRequest): Observable<NutritionPlanRecommendation> {
    return this.http.post<NutritionPlanRecommendation>(`${environment.apiUrl}/nutrition/plans/generate`, request);
  }

  createPlan(plan: NutritionPlan): Observable<NutritionPlan> {
    return this.http.post<NutritionPlan>(`${environment.apiUrl}/nutrition/plans`, plan);
  }

  deletePlan(id: number): Observable<void> {
    return this.http.delete<void>(`${environment.apiUrl}/nutrition/plans/${id}`);
  }
}
