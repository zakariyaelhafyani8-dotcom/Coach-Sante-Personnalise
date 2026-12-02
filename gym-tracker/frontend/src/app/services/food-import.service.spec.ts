import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { FoodImportService } from './food-import.service';
import { environment } from '../../environments/environment';

describe('FoodImportService', () => {
  let service: FoodImportService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(FoodImportService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('explicitly imports external food and supports admin ML dry-run', () => {
    service.importFood({ externalProvider: 'OPEN_FOOD_FACTS', externalId: '123', barcode: '12345678' }).subscribe();
    const imported = httpMock.expectOne(`${environment.apiUrl}/foods/import`);
    expect(imported.request.body).toEqual({ externalProvider: 'OPEN_FOOD_FACTS', externalId: '123', barcode: '12345678' });
    imported.flush({ food: { id: 1, name: 'X', nutritionBasis: 'UNKNOWN', sourceType: 'EXTERNAL_IMPORTED' }, duplicate: false, message: 'ok' });

    service.importMlCatalog({ dryRun: true, page: 0, size: 100 }).subscribe();
    httpMock.expectOne(`${environment.apiUrl}/foods/admin/import-ml`).flush({ totalCandidates: 0, imported: 0, skippedExisting: 0, invalid: 0, unknownNutritionBasis: 0, page: 0, size: 100, nextOffset: 0, dryRun: true });
  });
});
