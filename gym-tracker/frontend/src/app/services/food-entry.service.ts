import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  CreateFoodEntryRequest,
  FoodEntryDto,
  UpdateFoodEntryRequest
} from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class FoodEntryService {
  private http = inject(HttpClient);

  addEntry(mealId: number, request: CreateFoodEntryRequest): Observable<FoodEntryDto> {
    return this.http.post<FoodEntryDto>(`${environment.apiUrl}/nutrition/meals/${mealId}/entries`, request);
  }

  getEntries(mealId: number): Observable<FoodEntryDto[]> {
    return this.http.get<FoodEntryDto[]>(`${environment.apiUrl}/nutrition/meals/${mealId}/entries`);
  }

  getEntry(mealId: number, entryId: number): Observable<FoodEntryDto> {
    return this.http.get<FoodEntryDto>(`${environment.apiUrl}/nutrition/meals/${mealId}/entries/${entryId}`);
  }

  updateEntry(mealId: number, entryId: number, request: UpdateFoodEntryRequest): Observable<FoodEntryDto> {
    return this.http.put<FoodEntryDto>(`${environment.apiUrl}/nutrition/meals/${mealId}/entries/${entryId}`, request);
  }

  deleteEntry(mealId: number, entryId: number): Observable<void> {
    return this.http.delete<void>(`${environment.apiUrl}/nutrition/meals/${mealId}/entries/${entryId}`);
  }
}
