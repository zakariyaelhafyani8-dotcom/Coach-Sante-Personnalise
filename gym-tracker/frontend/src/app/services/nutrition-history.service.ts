import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { NutritionHistoryDto, NutritionHistoryPeriod, PageResponse } from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class NutritionHistoryService {
  private http = inject(HttpClient);

  getHistory(query: {
    from?: string;
    to?: string;
    period?: NutritionHistoryPeriod;
    timezone?: string;
    page?: number;
    size?: number;
  } = {}): Observable<PageResponse<NutritionHistoryDto>> {
    let params = new HttpParams()
      .set('timezone', query.timezone ?? 'UTC')
      .set('page', query.page ?? 0)
      .set('size', query.size ?? 20);
    if (query.from) params = params.set('from', query.from);
    if (query.to) params = params.set('to', query.to);
    if (query.period) params = params.set('period', query.period);
    return this.http.get<PageResponse<NutritionHistoryDto>>(`${environment.apiUrl}/nutrition/history`, { params });
  }
}
