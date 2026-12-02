import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Program,
  ProgramAdaptation,
  ProgramEditPreview,
  ProgramEditRequest,
  ProgramEvaluation,
  ProgramFeedback,
  ProgramRequest,
  ProgramSummary,
  ProgramVersion
} from '../models/gym.models';

@Injectable({
  providedIn: 'root'
})
export class ProgramService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/programs`;

  getPrograms(): Observable<ProgramSummary[]> {
    return this.http.get<ProgramSummary[]>(this.base);
  }

  getProgram(id: number): Observable<Program> {
    return this.http.get<Program>(`${this.base}/${id}`);
  }

  getVersion(id: number, versionNumber: number): Observable<ProgramVersion> {
    return this.http.get<ProgramVersion>(`${this.base}/${id}/versions/${versionNumber}`);
  }

  generate(request: ProgramRequest, idempotencyKey?: string): Observable<Program> {
    const key = idempotencyKey ?? this.newKey();
    const headers = new HttpHeaders({ 'Idempotency-Key': key });
    return this.http.post<Program>(`${this.base}/generate`, request, { headers });
  }

  updateStatus(id: number, status: string): Observable<Program> {
    return this.http.patch<Program>(`${this.base}/${id}/status`, null, { params: { status } });
  }

  deleteProgram(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }

  getEvaluation(id: number): Observable<ProgramEvaluation> {
    return this.http.get<ProgramEvaluation>(`${this.base}/${id}/evaluation`);
  }

  reassess(id: number): Observable<Program> {
    return this.http.post<Program>(`${this.base}/${id}/reassess`, {});
  }

  submitFeedback(id: number, feedback: ProgramFeedback): Observable<ProgramFeedback> {
    return this.http.post<ProgramFeedback>(`${this.base}/${id}/feedback`, feedback);
  }

  getFeedback(id: number): Observable<ProgramFeedback[]> {
    return this.http.get<ProgramFeedback[]>(`${this.base}/${id}/feedback`);
  }

  getAdaptations(id: number): Observable<ProgramAdaptation[]> {
    return this.http.get<ProgramAdaptation[]>(`${this.base}/${id}/adaptations`);
  }

  previewEdit(id: number, request: ProgramEditRequest): Observable<ProgramEditPreview> {
    return this.http.post<ProgramEditPreview>(`${this.base}/${id}/edits/preview`, request);
  }

  saveEdit(id: number, request: ProgramEditRequest): Observable<Program> {
    return this.http.post<Program>(`${this.base}/${id}/edits`, request);
  }

  private newKey(): string {
    const cryptoRef = globalThis.crypto as Crypto | undefined;
    if (cryptoRef?.randomUUID) {
      return cryptoRef.randomUUID();
    }
    return `program-${Date.now()}-${Math.random().toString(36).slice(2)}`;
  }
}
