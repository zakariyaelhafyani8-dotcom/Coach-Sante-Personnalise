import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AiService } from './ai.service';
import { environment } from '../../environments/environment';

describe('AiService', () => {
  let service: AiService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('posts coach requests to the central AI endpoint', () => {
    const payload = { message: 'chest workout', topN: 5 };

    service.coach(payload as any).subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/ai/coach`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush({});
  });

  it('reads AI health through the central backend', () => {
    service.getHealth().subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/ai/health`);
    expect(request.request.method).toBe('GET');
    request.flush({ status: 'ok' });
  });
});
