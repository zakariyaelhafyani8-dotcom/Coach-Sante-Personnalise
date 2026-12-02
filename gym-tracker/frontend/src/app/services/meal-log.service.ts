import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  CreateMealRequest,
  MealLogDto,
  MealType,
  PageResponse,
  UpdateMealRequest
} from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class MealLogService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/nutrition/meals`;

  createMeal(request: CreateMealRequest): Observable<MealLogDto> {
    return this.http.post<MealLogDto>(this.base, request);
  }

  getMeals(query: {
    date?: string;
    from?: string;
    to?: string;
    mealType?: MealType | '';
    page?: number;
    size?: number;
  } = {}): Observable<PageResponse<MealLogDto>> {
    let params = new HttpParams()
      .set('page', query.page ?? 0)
      .set('size', query.size ?? 20);
    if (query.date) params = params.set('date', query.date);
    if (query.from) params = params.set('from', query.from);
    if (query.to) params = params.set('to', query.to);
    if (query.mealType) params = params.set('mealType', query.mealType);
    return this.http.get<PageResponse<MealLogDto>>(this.base, { params });
  }

  getMeal(mealId: number): Observable<MealLogDto> {
    return this.http.get<MealLogDto>(`${this.base}/${mealId}`);
  }

  updateMeal(mealId: number, request: UpdateMealRequest): Observable<MealLogDto> {
    return this.http.put<MealLogDto>(`${this.base}/${mealId}`, request);
  }

  deleteMeal(mealId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${mealId}`);
  }
}
