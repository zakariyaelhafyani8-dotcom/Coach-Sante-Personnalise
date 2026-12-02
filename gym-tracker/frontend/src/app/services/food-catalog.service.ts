import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { FoodCatalogPage, FoodDto, FoodSourceType } from '../models/gym.models';

export interface FoodCatalogQuery {
  page?: number;
  size?: number;
  sort?: string;
  search?: string;
  category?: string;
  brand?: string;
  barcode?: string;
  source?: FoodSourceType | '';
  includeCustom?: boolean;
}

@Injectable({ providedIn: 'root' })
export class FoodCatalogService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/foods`;

  list(query: FoodCatalogQuery = {}): Observable<FoodCatalogPage> {
    let params = new HttpParams()
      .set('page', query.page ?? 0)
      .set('size', query.size ?? 20)
      .set('includeCustom', query.includeCustom ?? true);
    if (query.sort) params = params.set('sort', query.sort);
    if (query.search) params = params.set('search', query.search);
    if (query.category) params = params.set('category', query.category);
    if (query.brand) params = params.set('brand', query.brand);
    if (query.barcode) params = params.set('barcode', query.barcode);
    if (query.source) params = params.set('source', query.source);
    return this.http.get<FoodCatalogPage>(this.base, { params });
  }

  search(query: FoodCatalogQuery = {}): Observable<FoodCatalogPage> {
    let params = new HttpParams()
      .set('page', query.page ?? 0)
      .set('size', query.size ?? 20)
      .set('includeCustom', query.includeCustom ?? true);
    if (query.search) params = params.set('search', query.search);
    if (query.category) params = params.set('category', query.category);
    if (query.brand) params = params.set('brand', query.brand);
    if (query.barcode) params = params.set('barcode', query.barcode);
    if (query.source) params = params.set('source', query.source);
    if (query.sort) params = params.set('sort', query.sort);
    return this.http.get<FoodCatalogPage>(`${this.base}/search`, { params });
  }

  getById(id: number): Observable<FoodDto> {
    return this.http.get<FoodDto>(`${this.base}/${id}`);
  }

  findByBarcode(barcode: string): Observable<FoodDto> {
    return this.http.get<FoodDto>(`${this.base}/barcode/${encodeURIComponent(barcode)}`);
  }
}
