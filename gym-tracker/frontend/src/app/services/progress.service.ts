import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ProgressRecord } from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class ProgressService {
  private http = inject(HttpClient);

  getRecords(): Observable<ProgressRecord[]> {
    return this.http.get<ProgressRecord[]>(`${environment.apiUrl}/progress`);
  }

  addRecord(record: ProgressRecord): Observable<ProgressRecord> {
    return this.http.post<ProgressRecord>(`${environment.apiUrl}/progress`, record);
  }

  deleteRecord(id: number): Observable<void> {
    return this.http.delete<void>(`${environment.apiUrl}/progress/${id}`);
  }
}
