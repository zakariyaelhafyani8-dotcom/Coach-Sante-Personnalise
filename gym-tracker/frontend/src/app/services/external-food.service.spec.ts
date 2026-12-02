import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { ExternalFoodService } from './external-food.service';
import { environment } from '../../environments/environment';

describe('ExternalFoodService', () => {
  let service: ExternalFoodService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(ExternalFoodService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('uses Spring Boot only and never contacts the external provider directly', () => {
    service.search('nutella', 'OPEN_FOOD_FACTS', 1, 10).subscribe();
    const search = httpMock.expectOne(req => req.url === `${environment.apiUrl}/foods/external/search`);
    expect(search.request.params.get('provider')).toBe('OPEN_FOOD_FACTS');
    expect(search.request.params.get('query')).toBe('nutella');
    expect(search.request.params.get('page')).toBe('1');
    expect(search.request.params.get('size')).toBe('10');
    search.flush([]);

    service.findByBarcode('3017620422003').subscribe();
    const barcode = httpMock.expectOne(req => req.url === `${environment.apiUrl}/foods/external/barcode/3017620422003` && req.params.get('provider') === 'OPEN_FOOD_FACTS');
    barcode.flush({ externalProvider: 'OPEN_FOOD_FACTS', name: 'Nutella', nutritionBasis: 'UNKNOWN', referenceUnit: 'g', nutrition: {}, missingFields: [], alreadyImported: false });
  });
});
