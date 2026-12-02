import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { NutritionGoalService } from './nutrition-goal.service';
import { environment } from '../../environments/environment';

describe('NutritionGoalService', () => {
  let service: NutritionGoalService;
  let httpMock: HttpTestingController;
  beforeEach(() => { TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }); service = TestBed.inject(NutritionGoalService); httpMock = TestBed.inject(HttpTestingController); });
  afterEach(() => httpMock.verify());

  it('gets and updates nutrition goals', () => {
    service.getGoals('Europe/Paris').subscribe(); const get = httpMock.expectOne(req => req.url === `${environment.apiUrl}/nutrition/goals` && req.method === 'GET'); expect(get.request.params.get('timezone')).toBe('Europe/Paris'); get.flush(null);
    service.updateGoals({ dailyCalories: 2000, proteinGoal: 140, fiberGoal: 30 }).subscribe(); const put = httpMock.expectOne(req => req.method === 'PUT' && req.url === `${environment.apiUrl}/nutrition/goals`); expect(put.request.body).toEqual({ dailyCalories: 2000, proteinGoal: 140, fiberGoal: 30 }); put.flush({});
  });
});
