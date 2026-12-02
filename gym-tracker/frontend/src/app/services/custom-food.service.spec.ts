import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { CustomFoodService } from './custom-food.service';
import { environment } from '../../environments/environment';

describe('CustomFoodService', () => {
  let service: CustomFoodService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(CustomFoodService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('creates, lists, updates and deletes private custom foods', () => {
    const request = { name: 'Fèves maison', referenceUnit: 'g' as const, nutritionBasis: 'UNKNOWN' as const, calories: undefined };
    service.create(request).subscribe();
    httpMock.expectOne(req => req.method === 'POST' && req.url === `${environment.apiUrl}/foods/custom`).flush({ id: 1, ...request });

    service.list().subscribe();
    httpMock.expectOne(`${environment.apiUrl}/foods/custom`).flush([]);

    service.update(1, request).subscribe();
    httpMock.expectOne(req => req.method === 'PUT' && req.url === `${environment.apiUrl}/foods/custom/1`).flush({ id: 1, ...request });

    service.delete(1).subscribe();
    httpMock.expectOne(req => req.method === 'DELETE' && req.url === `${environment.apiUrl}/foods/custom/1`).flush(null);
  });
});
