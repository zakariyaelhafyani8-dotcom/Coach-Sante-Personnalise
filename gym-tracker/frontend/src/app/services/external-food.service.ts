import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ExternalFoodDto } from '../models/gym.models';

@Injectable({ providedIn: 'root' })
export class ExternalFoodService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/foods/external`;

  search(query: string, provider = 'OPEN_FOOD_FACTS', page = 0, size = 20): Observable<ExternalFoodDto[]> {
    const params = new HttpParams()
      .set('provider', provider)
      .set('query', query)
      .set('page', page)
      .set('size', size);
    return this.http.get<ExternalFoodDto[]>(`${this.base}/search`, { params });
  }

  findByBarcode(barcode: string, provider = 'OPEN_FOOD_FACTS'): Observable<ExternalFoodDto> {
    const params = new HttpParams().set('provider', provider);
    return this.http.get<ExternalFoodDto>(`${this.base}/barcode/${encodeURIComponent(barcode)}`, { params });
  }
}
