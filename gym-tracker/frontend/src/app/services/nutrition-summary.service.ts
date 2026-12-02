import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { DailyNutritionSummaryDto } from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class NutritionSummaryService {
  private http = inject(HttpClient);

  getDailySummary(date: string, timezone: string): Observable<DailyNutritionSummaryDto> {
    const params = new HttpParams().set('date', date).set('timezone', timezone);
    return this.http.get<DailyNutritionSummaryDto>(`${environment.apiUrl}/nutrition/daily-summary`, { params });
  }
}
