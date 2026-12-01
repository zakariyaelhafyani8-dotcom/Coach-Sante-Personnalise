import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { WorkoutSession } from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class WorkoutService {
  private http = inject(HttpClient);

  getWorkouts(): Observable<WorkoutSession[]> {
    return this.http.get<WorkoutSession[]>(`${environment.apiUrl}/workouts`);
  }

  getWorkout(id: number): Observable<WorkoutSession> {
    return this.http.get<WorkoutSession>(`${environment.apiUrl}/workouts/${id}`);
  }

  createWorkout(workout: WorkoutSession): Observable<WorkoutSession> {
    return this.http.post<WorkoutSession>(`${environment.apiUrl}/workouts`, workout);
  }

  updateWorkout(id: number, workout: WorkoutSession): Observable<WorkoutSession> {
    return this.http.put<WorkoutSession>(`${environment.apiUrl}/workouts/${id}`, workout);
  }

  deleteWorkout(id: number): Observable<void> {
    return this.http.delete<void>(`${environment.apiUrl}/workouts/${id}`);
  }
}
