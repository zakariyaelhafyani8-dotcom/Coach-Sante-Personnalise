import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { MealFromRecommendationRequest, MealLogDto } from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class RecommendationConversionService {
  private http = inject(HttpClient);

  convertFromRecommendation(request: MealFromRecommendationRequest): Observable<MealLogDto> {
    return this.http.post<MealLogDto>(`${environment.apiUrl}/nutrition/meals/from-recommendation`, request);
  }
}
