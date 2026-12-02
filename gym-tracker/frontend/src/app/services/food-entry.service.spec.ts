import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { FoodEntryService } from './food-entry.service';
import { environment } from '../../environments/environment';

describe('FoodEntryService', () => {
  let service: FoodEntryService;
  let httpMock: HttpTestingController;
  beforeEach(() => { TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] }); service = TestBed.inject(FoodEntryService); httpMock = TestBed.inject(HttpTestingController); });
  afterEach(() => httpMock.verify());

  it('adds, lists, reads, updates and deletes entries', () => {
    service.addEntry(1, { foodId: 2, quantity: 150, unit: 'g' }).subscribe(); httpMock.expectOne(req => req.method === 'POST' && req.url === `${environment.apiUrl}/nutrition/meals/1/entries`).flush({});
    service.getEntries(1).subscribe(); httpMock.expectOne(`${environment.apiUrl}/nutrition/meals/1/entries`).flush([]);
    service.getEntry(1, 3).subscribe(); httpMock.expectOne(`${environment.apiUrl}/nutrition/meals/1/entries/3`).flush({});
    service.updateEntry(1, 3, { quantity: 300, unit: 'g' }).subscribe(); httpMock.expectOne(req => req.method === 'PUT' && req.url === `${environment.apiUrl}/nutrition/meals/1/entries/3`).flush({});
    service.deleteEntry(1, 3).subscribe(); httpMock.expectOne(req => req.method === 'DELETE' && req.url === `${environment.apiUrl}/nutrition/meals/1/entries/3`).flush(null);
  });
});
