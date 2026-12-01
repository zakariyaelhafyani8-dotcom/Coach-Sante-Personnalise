import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Exercise, MuscleGroup } from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class ExerciseService {
  private http = inject(HttpClient);

  getExercises(muscleGroup?: MuscleGroup | string, search?: string): Observable<Exercise[]> {
    let params = new HttpParams();
    if (muscleGroup && muscleGroup !== 'ALL') {
      params = params.set('muscleGroup', muscleGroup);
    }
    if (search && search.trim()) {
      params = params.set('search', search.trim());
    }
    return this.http.get<Exercise[]>(`${environment.apiUrl}/exercises`, { params });
  }

  getExerciseById(id: number): Observable<Exercise> {
    return this.http.get<Exercise>(`${environment.apiUrl}/exercises/${id}`);
  }

  createCustomExercise(exercise: Partial<Exercise>): Observable<Exercise> {
    return this.http.post<Exercise>(`${environment.apiUrl}/exercises`, exercise);
  }

  getMuscleGroups(): Observable<{ key: string; name: string }[]> {
    return this.http.get<{ key: string; name: string }[]>(`${environment.apiUrl}/exercises/muscle-groups`);
  }
}
