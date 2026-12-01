import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { WorkoutPlanService } from './workout-plan.service';
import { environment } from '../../environments/environment';

describe('WorkoutPlanService', () => {
  let service: WorkoutPlanService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(WorkoutPlanService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('generates a plan through the Spring Boot endpoint', () => {
    const payload = { title: 'Chest plan', prompt: 'chest dumbbell', exerciseCount: 3 };

    service.generatePlan(payload as any).subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/workouts/generate`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush({});
  });

  it('lists workout plans', () => {
    service.getPlans().subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/workout-plans`);
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });
});
