import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  HealthAdherenceDto,
  HealthBodyProgressDto,
  HealthDashboardDto,
  HealthGoalsSummaryDto,
  HealthInsightsResponseDto,
  HealthNutritionSummaryDto,
  HealthOverviewDto,
  HealthTrendsResponseDto,
  HealthWorkoutSummaryDto,
  HealthPeriod,
  HealthTrendMetric
} from './models/health-dashboard.models';

@Injectable({ providedIn: 'root' })
export class HealthDashboardService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/health-dashboard`;

  getOverview(period: HealthPeriod): Observable<HealthOverviewDto> { return this.http.get<HealthOverviewDto>(`${this.base}/overview`, { params: params(period) }); }
  getDashboard(period: HealthPeriod): Observable<HealthDashboardDto> { return this.http.get<HealthOverviewDto>(this.base, { params: params(period) }); }
  getNutrition(period: HealthPeriod): Observable<HealthNutritionSummaryDto> { return this.http.get<HealthNutritionSummaryDto>(`${this.base}/nutrition`, { params: params(period) }); }
  getWorkouts(period: HealthPeriod): Observable<HealthWorkoutSummaryDto> { return this.http.get<HealthWorkoutSummaryDto>(`${this.base}/workouts`, { params: params(period) }); }
  getBodyProgress(period: HealthPeriod): Observable<HealthBodyProgressDto> { return this.http.get<HealthBodyProgressDto>(`${this.base}/body-progress`, { params: params(period) }); }
  getGoals(period: HealthPeriod): Observable<HealthGoalsSummaryDto> { return this.http.get<HealthGoalsSummaryDto>(`${this.base}/goals`, { params: params(period) }); }
  getAdherence(period: HealthPeriod): Observable<HealthAdherenceDto> { return this.http.get<HealthAdherenceDto>(`${this.base}/adherence`, { params: params(period) }); }
  getTrends(period: HealthPeriod, metrics?: HealthTrendMetric[]): Observable<HealthTrendsResponseDto> {
    let p = params(period);
    if (metrics?.length) p = p.set('metrics', metrics.join(','));
    return this.http.get<HealthTrendsResponseDto>(`${this.base}/trends`, { params: p });
  }
  getInsights(period: HealthPeriod): Observable<HealthInsightsResponseDto> { return this.http.get<HealthInsightsResponseDto>(`${this.base}/insights`, { params: params(period) }); }
}

function params(period: HealthPeriod): HttpParams {
  let p = new HttpParams().set('period', period.period).set('timezone', period.timezone);
  if (period.from) p = p.set('from', period.from);
  if (period.to) p = p.set('to', period.to);
  return p;
}
