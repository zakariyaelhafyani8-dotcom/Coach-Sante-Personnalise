import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { FoodCatalogService } from './food-catalog.service';
import { environment } from '../../environments/environment';

describe('FoodCatalogService', () => {
  let service: FoodCatalogService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(FoodCatalogService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('lists internal foods with filters, pagination and sorting', () => {
    service.list({ page: 2, size: 5, sort: 'name,desc', search: 'riz', category: 'grain', brand: 'Marque', barcode: '12345678', source: 'CUSTOM', includeCustom: true }).subscribe();
    const request = httpMock.expectOne(req => req.url === `${environment.apiUrl}/foods` && req.method === 'GET');
    expect(request.request.params.get('page')).toBe('2');
    expect(request.request.params.get('size')).toBe('5');
    expect(request.request.params.get('sort')).toBe('name,desc');
    expect(request.request.params.get('search')).toBe('riz');
    expect(request.request.params.get('category')).toBe('grain');
    expect(request.request.params.get('brand')).toBe('Marque');
    expect(request.request.params.get('barcode')).toBe('12345678');
    expect(request.request.params.get('source')).toBe('CUSTOM');
    expect(request.request.params.get('includeCustom')).toBe('true');
    request.flush({ content: [], totalElements: 0, totalPages: 0, number: 2, size: 5 });
  });

  it('searches, loads details and barcode', () => {
    service.search({ search: 'pomme' }).subscribe();
    httpMock.expectOne(req => req.url.endsWith('/foods/search') && req.params.get('search') === 'pomme').flush({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 });

    service.getById(7).subscribe();
    httpMock.expectOne(`${environment.apiUrl}/foods/7`).flush({ id: 7, name: 'Pomme' });

    service.findByBarcode('12345678').subscribe();
    httpMock.expectOne(`${environment.apiUrl}/foods/barcode/12345678`).flush({ id: 7, name: 'Pomme' });
  });
});
