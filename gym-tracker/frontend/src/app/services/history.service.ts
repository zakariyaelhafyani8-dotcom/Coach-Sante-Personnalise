import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { HistoryResponse } from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class HistoryService {
  private http = inject(HttpClient);

  getHistory(): Observable<HistoryResponse> {
    return this.http.get<HistoryResponse>(`${environment.apiUrl}/history`);
  }
}
