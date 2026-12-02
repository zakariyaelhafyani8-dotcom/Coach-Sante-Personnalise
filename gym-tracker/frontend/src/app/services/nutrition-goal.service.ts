import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { NutritionGoalDto, UpdateNutritionGoalRequest } from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class NutritionGoalService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/nutrition/goals`;

  getGoals(timezone: string): Observable<NutritionGoalDto | null> {
    return this.http.get<NutritionGoalDto | null>(this.base, { params: new HttpParams().set('timezone', timezone) });
  }

  updateGoals(request: UpdateNutritionGoalRequest): Observable<NutritionGoalDto> {
    return this.http.put<NutritionGoalDto>(this.base, request);
  }
}
