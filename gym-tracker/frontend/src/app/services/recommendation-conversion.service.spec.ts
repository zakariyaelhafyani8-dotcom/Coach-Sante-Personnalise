import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { RecommendationConversionService } from './recommendation-conversion.service';
import { environment } from '../../environments/environment';
import { MealType } from '../models/gym.models';

describe('RecommendationConversionService', () => {
  let service: RecommendationConversionService;
  let httpMock: HttpTestingController;
  beforeEach(() => { TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }); service = TestBed.inject(RecommendationConversionService); httpMock = TestBed.inject(HttpTestingController); });
  afterEach(() => httpMock.verify());

  it('posts explicit confirmed recommendation', () => {
    const request = { confirmed: true, recommendationId: 1, mealDate: '2026-12-01', mealType: MealType.LUNCH, entries: [{ mealItemId: 2, foodId: 3, quantity: 150, unit: 'g' }] };
    service.convertFromRecommendation(request).subscribe();
    const http = httpMock.expectOne(req => req.url === `${environment.apiUrl}/nutrition/meals/from-recommendation` && req.method === 'POST'); expect(http.request.body).toEqual(request); http.flush({});
  });
});
