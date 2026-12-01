import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { GenerateWorkoutRequest, WorkoutPlan } from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class WorkoutPlanService {
  private http = inject(HttpClient);

  getPlans(): Observable<WorkoutPlan[]> {
    return this.http.get<WorkoutPlan[]>(`${environment.apiUrl}/workout-plans`);
  }

  getPlan(id: number): Observable<WorkoutPlan> {
    return this.http.get<WorkoutPlan>(`${environment.apiUrl}/workout-plans/${id}`);
  }

  createPlan(plan: WorkoutPlan): Observable<WorkoutPlan> {
    return this.http.post<WorkoutPlan>(`${environment.apiUrl}/workout-plans`, plan);
  }

  deletePlan(id: number): Observable<void> {
    return this.http.delete<void>(`${environment.apiUrl}/workout-plans/${id}`);
  }

  generatePlan(request: GenerateWorkoutRequest): Observable<WorkoutPlan> {
    return this.http.post<WorkoutPlan>(`${environment.apiUrl}/workouts/generate`, request);
  }
}
