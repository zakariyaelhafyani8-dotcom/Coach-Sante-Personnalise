import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { DailyActivity, LifestyleRecord, SleepRecord } from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class LifestyleService {
  private http = inject(HttpClient);

  getRecords(): Observable<LifestyleRecord[]> {
    return this.http.get<LifestyleRecord[]>(`${environment.apiUrl}/lifestyle/records`);
  }

  getSleep(): Observable<SleepRecord[]> {
    return this.http.get<SleepRecord[]>(`${environment.apiUrl}/lifestyle/sleep`);
  }

  addSleep(record: SleepRecord): Observable<SleepRecord> {
    return this.http.post<SleepRecord>(`${environment.apiUrl}/lifestyle/sleep`, record);
  }

  getActivity(): Observable<DailyActivity[]> {
    return this.http.get<DailyActivity[]>(`${environment.apiUrl}/lifestyle/activity`);
  }

  addActivity(record: DailyActivity): Observable<DailyActivity> {
    return this.http.post<DailyActivity>(`${environment.apiUrl}/lifestyle/activity`, record);
  }
}
