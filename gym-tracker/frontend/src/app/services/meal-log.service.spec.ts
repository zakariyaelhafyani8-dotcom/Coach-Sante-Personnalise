import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { MealLogService } from './meal-log.service';
import { environment } from '../../environments/environment';
import { MealType } from '../models/gym.models';

describe('MealLogService', () => {
  let service: MealLogService;
  let httpMock: HttpTestingController;
  beforeEach(() => { TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }); service = TestBed.inject(MealLogService); httpMock = TestBed.inject(HttpTestingController); });
  afterEach(() => httpMock.verify());

  it('uses exact Phase 3 URLs and params', () => {
    service.createMeal({ mealType: MealType.LUNCH, mealDate: '2026-12-01', entries: [] }).subscribe();
    httpMock.expectOne(req => req.method === 'POST' && req.url === `${environment.apiUrl}/nutrition/meals`).flush({});

    service.getMeals({ date: '2026-12-01', mealType: MealType.SNACK, page: 1, size: 10 }).subscribe();
    const list = httpMock.expectOne(req => req.url === `${environment.apiUrl}/nutrition/meals` && req.method === 'GET');
    expect(list.request.params.get('date')).toBe('2026-12-01'); expect(list.request.params.get('mealType')).toBe('SNACK'); expect(list.request.params.get('page')).toBe('1'); expect(list.request.params.get('size')).toBe('10'); list.flush({ content: [], totalElements: 0, totalPages: 0, number: 1, size: 10 });

    service.getMeal(2).subscribe(); httpMock.expectOne(`${environment.apiUrl}/nutrition/meals/2`).flush({});
    service.updateMeal(2, { mealType: MealType.DINNER, mealDate: '2026-12-01' }).subscribe(); httpMock.expectOne(req => req.method === 'PUT' && req.url === `${environment.apiUrl}/nutrition/meals/2`).flush({});
    service.deleteMeal(2).subscribe(); httpMock.expectOne(req => req.method === 'DELETE' && req.url === `${environment.apiUrl}/nutrition/meals/2`).flush(null);
  });
});
