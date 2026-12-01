import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  AiHealth,
  CoachMessage,
  CoachRequest,
  CoachResponse,
  ExerciseRecResponse,
  ExerciseRecommendRequest,
  LifestyleAnalyzeRequest,
  LifestyleAnalyzeResponse,
  NutritionRecResponse,
  NutritionRecommendRequest
} from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class AiService {
  private http = inject(HttpClient);

  coach(request: CoachRequest): Observable<CoachResponse> {
    return this.http.post<CoachResponse>(`${environment.apiUrl}/ai/coach`, request);
  }

  getChat(): Observable<CoachMessage[]> {
    return this.http.get<CoachMessage[]>(`${environment.apiUrl}/ai/chat`);
  }

  recommendExercises(request: ExerciseRecommendRequest): Observable<ExerciseRecResponse> {
    return this.http.post<ExerciseRecResponse>(`${environment.apiUrl}/ai/exercises/recommend`, request);
  }

  recommendNutrition(request: NutritionRecommendRequest): Observable<NutritionRecResponse> {
    return this.http.post<NutritionRecResponse>(`${environment.apiUrl}/ai/nutrition/recommend`, request);
  }

  analyzeLifestyle(request: LifestyleAnalyzeRequest): Observable<LifestyleAnalyzeResponse> {
    return this.http.post<LifestyleAnalyzeResponse>(`${environment.apiUrl}/ai/lifestyle/analyze`, request);
  }

  getHealth(): Observable<AiHealth> {
    return this.http.get<AiHealth>(`${environment.apiUrl}/ai/health`);
  }
}
