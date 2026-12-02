import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { NutritionSummaryService } from './nutrition-summary.service';
import { environment } from '../../environments/environment';

describe('NutritionSummaryService', () => {
  let service: NutritionSummaryService;
  let httpMock: HttpTestingController;
  beforeEach(() => { TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }); service = TestBed.inject(NutritionSummaryService); httpMock = TestBed.inject(HttpTestingController); });
  afterEach(() => httpMock.verify());

  it('requests date and timezone', () => {
    service.getDailySummary('2026-12-01', 'Europe/Paris').subscribe();
    const request = httpMock.expectOne(req => req.url === `${environment.apiUrl}/nutrition/daily-summary` && req.method === 'GET');
    expect(request.request.params.get('date')).toBe('2026-12-01'); expect(request.request.params.get('timezone')).toBe('Europe/Paris'); request.flush({});
  });
});
