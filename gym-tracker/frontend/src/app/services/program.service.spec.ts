import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { ProgramService } from './program.service';
import { environment } from '../../environments/environment';

describe('ProgramService', () => {
  let service: ProgramService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(ProgramService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('generates a program with an idempotency header', () => {
    const payload = { request: 'upper lower hypertrophy', daysPerWeek: 4 };

    service.generate(payload, 'test-key').subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/programs/generate`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    expect(request.request.headers.get('Idempotency-Key')).toBe('test-key');
    request.flush({});
  });

  it('lists and loads programs', () => {
    service.getPrograms().subscribe();
    httpMock.expectOne(`${environment.apiUrl}/programs`).flush([]);

    service.getProgram(7).subscribe();
    const detail = httpMock.expectOne(`${environment.apiUrl}/programs/7`);
    expect(detail.request.method).toBe('GET');
    detail.flush({});
  });

  it('submits feedback and requests reassessment', () => {
    const feedback = { difficulty: 8, painLevel: 2, completionPct: 90 };

    service.submitFeedback(3, feedback).subscribe();
    const feedbackRequest = httpMock.expectOne(`${environment.apiUrl}/programs/3/feedback`);
    expect(feedbackRequest.request.method).toBe('POST');
    expect(feedbackRequest.request.body).toEqual(feedback);
    feedbackRequest.flush({});

    service.reassess(3).subscribe();
    const reassessRequest = httpMock.expectOne(`${environment.apiUrl}/programs/3/reassess`);
    expect(reassessRequest.request.method).toBe('POST');
    reassessRequest.flush({});
  });

  it('previews and saves program edits against dedicated endpoints', () => {
    const editPayload = {
      baseVersionNumber: 1,
      notes: 'Added a pull exercise',
      days: [
        {
          programDayId: 10,
          dayIndex: 1,
          name: 'Day 1 - Upper',
          focusMuscles: ['Chest', 'Back'],
          exercises: [
            {
              programExerciseId: 100,
              exerciseId: 5,
              sets: 4,
              repsMin: 8,
              repsMax: 12,
              rir: 2,
              restSeconds: 90
            }
          ]
        }
      ]
    };

    service.previewEdit(3, editPayload).subscribe();
    const previewReq = httpMock.expectOne(`${environment.apiUrl}/programs/3/edits/preview`);
    expect(previewReq.request.method).toBe('POST');
    expect(previewReq.request.body).toEqual(editPayload);
    previewReq.flush({ valid: true, baseVersionNumber: 1, proposedVersionNumber: 2, errors: [], warnings: [] });

    service.saveEdit(3, editPayload).subscribe();
    const saveReq = httpMock.expectOne(`${environment.apiUrl}/programs/3/edits`);
    expect(saveReq.request.method).toBe('POST');
    expect(saveReq.request.body).toEqual(editPayload);
    saveReq.flush({ id: 3, currentVersionNumber: 2 });
  });
});
