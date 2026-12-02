import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { CustomFoodRequest, FoodDto } from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class CustomFoodService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/foods/custom`;

  list(): Observable<FoodDto[]> {
    return this.http.get<FoodDto[]>(this.base);
  }

  create(request: CustomFoodRequest): Observable<FoodDto> {
    return this.http.post<FoodDto>(this.base, request);
  }

  update(id: number, request: CustomFoodRequest): Observable<FoodDto> {
    return this.http.put<FoodDto>(`${this.base}/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }
}
