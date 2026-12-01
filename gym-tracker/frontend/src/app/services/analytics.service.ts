import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AnalyticsResponse, MuscleGroup } from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class AnalyticsService {
  private http = inject(HttpClient);

  getAnalytics(muscleGroup?: MuscleGroup | string, period: string = 'MONTH'): Observable<AnalyticsResponse> {
    let params = new HttpParams().set('period', period);
    if (muscleGroup && muscleGroup !== 'ALL') {
      params = params.set('muscleGroup', muscleGroup);
    }
    return this.http.get<AnalyticsResponse>(`${environment.apiUrl}/analytics`, { params });
  }
}
