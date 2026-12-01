import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { NotificationService } from './notification.service';
import { environment } from '../../environments/environment';

describe('NotificationService', () => {
  let service: NotificationService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(NotificationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('loads notifications and tracks unread count', () => {
    service.loadNotifications().subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/notifications`);
    expect(request.request.method).toBe('GET');
    request.flush([
      { id: 1, title: 'Sleep', message: 'Improve sleep', isRead: false, createdAt: '2026-11-28' },
      { id: 2, title: 'Workout', message: 'New plan', isRead: true, createdAt: '2026-11-27' }
    ]);

    expect(service.unreadCount()).toBe(1);
  });

  it('marks a notification as read and updates the signal', () => {
    service.loadNotifications().subscribe();
    httpMock.expectOne(`${environment.apiUrl}/notifications`).flush([
      { id: 1, title: 'Sleep', message: 'Improve sleep', isRead: false, createdAt: '2026-11-28' }
    ]);

    service.markAsRead(1).subscribe();
    const patch = httpMock.expectOne(`${environment.apiUrl}/notifications/1/read`);
    expect(patch.request.method).toBe('PATCH');
    patch.flush({ id: 1, title: 'Sleep', message: 'Improve sleep', isRead: true, createdAt: '2026-11-28' });

    expect(service.unreadCount()).toBe(0);
  });
});
