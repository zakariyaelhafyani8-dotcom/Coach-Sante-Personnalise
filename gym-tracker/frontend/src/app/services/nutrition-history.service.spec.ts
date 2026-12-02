import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { NutritionHistoryService } from './nutrition-history.service';
import { environment } from '../../environments/environment';

describe('NutritionHistoryService', () => {
  let service: NutritionHistoryService;
  let httpMock: HttpTestingController;
  beforeEach(() => { TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }); service = TestBed.inject(NutritionHistoryService); httpMock = TestBed.inject(HttpTestingController); });
  afterEach(() => httpMock.verify());

  it('requests period, custom dates, timezone and pagination', () => {
    service.getHistory({ period: 'CUSTOM', from: '2026-11-01', to: '2026-12-01', timezone: 'Europe/Paris', page: 1, size: 10 }).subscribe();
    const request = httpMock.expectOne(req => req.url === `${environment.apiUrl}/nutrition/history` && req.method === 'GET');
    expect(request.request.params.get('period')).toBe('CUSTOM'); expect(request.request.params.get('from')).toBe('2026-11-01'); expect(request.request.params.get('to')).toBe('2026-12-01'); expect(request.request.params.get('page')).toBe('1'); expect(request.request.params.get('size')).toBe('10'); request.flush({ content: [], totalElements: 0, totalPages: 0, number: 1, size: 10 });
  });
});
