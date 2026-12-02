import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  FoodImportRequest,
  FoodImportResult,
  MlFoodImportReport,
  MlFoodImportRequest
} from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class FoodImportService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/foods`;

  importFood(request: FoodImportRequest): Observable<FoodImportResult> {
    return this.http.post<FoodImportResult>(`${this.base}/import`, request);
  }

  importMlCatalog(request: MlFoodImportRequest): Observable<MlFoodImportReport> {
    return this.http.post<MlFoodImportReport>(`${this.base}/admin/import-ml`, request);
  }
}
