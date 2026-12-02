import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { HealthDashboardService } from './health-dashboard.service';
import { environment } from '../../../environments/environment';
import { HealthPeriod } from './models/health-dashboard.models';

describe('HealthDashboardService', () => {
  let service: HealthDashboardService; let httpMock: HttpTestingController;
  const period: HealthPeriod = { period: 'CUSTOM', from: '2026-12-01', to: '2026-12-07', timezone: 'Europe/Paris' };
  beforeEach(() => { TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }); service = TestBed.inject(HealthDashboardService); httpMock = TestBed.inject(HttpTestingController); });
  afterEach(() => httpMock.verify());

  it('uses exact Phase 5 endpoints, period and timezone', () => {
    service.getOverview(period).subscribe(); const overview = httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/overview` && params(req.params)); expect(overview.request.params.get('from')).toBe('2026-12-01');
    service.getNutrition(period).subscribe(); httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/nutrition`).flush({});
    service.getWorkouts(period).subscribe(); httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/workouts`).flush({});
    service.getBodyProgress(period).subscribe(); httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/body-progress`).flush({});
    service.getGoals(period).subscribe(); httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/goals`).flush({});
    service.getAdherence(period).subscribe(); httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/adherence`).flush({});
    service.getTrends(period, ['CALORIES','WEIGHT']).subscribe(); const trends = httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/trends`); expect(trends.request.params.get('metrics')).toBe('CALORIES,WEIGHT'); trends.flush({});
    service.getInsights(period).subscribe(); httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/insights`).flush({});
    overview.flush({});
  });

  it('preserves nullable responses and propagates HTTP errors', () => {
    let received: unknown; service.getGoals(period).subscribe(value => received = value); httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/goals`).flush(null); expect(received).toBeNull();
    let failed = false; service.getNutrition(period).subscribe({ error: () => failed = true }); httpMock.expectOne(req => req.url === `${environment.apiUrl}/health-dashboard/nutrition`).flush({ message: 'error' }, { status: 500, statusText: 'Server Error' }); expect(failed).toBe(true);
  });
});

function params(p: { get(key:string): string|null }): boolean { return p.get('period') === 'CUSTOM' && p.get('to') === '2026-12-07' && p.get('timezone') === 'Europe/Paris'; }
