import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { NutritionService } from './nutrition.service';
import { environment } from '../../environments/environment';

describe('NutritionService', () => {
  let service: NutritionService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(NutritionService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('generates a daily or weekly nutrition plan through Gym-Tracker', () => {
    service.generatePlan({ planType: 'weekly', goal: 'muscle_gain', diet: 'vegan', mealsPerDay: 4 }).subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/nutrition/plans/generate`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      planType: 'weekly',
      goal: 'muscle_gain',
      diet: 'vegan',
      mealsPerDay: 4
    });
    request.flush({
      planType: 'weekly',
      daysCount: 7,
      title: '7-Day Muscle Gain Nutrition Plan',
      goal: 'muscle_gain',
      days: []
    });
  });

  it('saves a generated weekly plan with day indexes preserved', () => {
    const plan = {
      title: 'Plan semaine',
      goal: 'muscle_gain',
      planType: 'WEEKLY',
      daysCount: 7,
      meals: [{ foodName: 'Riz', dayIndex: 7, mealType: 'LUNCH' }]
    };

    service.createPlan(plan).subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/nutrition/plans`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(plan);
    request.flush({});
  });
});
