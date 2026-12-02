import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { HealthDashboardComponent } from './health-dashboard.component';
import { HealthDashboardService } from '../health-dashboard.service';
import { AuthService } from '../../../services/auth.service';

describe('HealthDashboardComponent', () => {
  let fixture: ComponentFixture<HealthDashboardComponent>;
  const service = {
    getNutrition: vi.fn().mockReturnValue(of({ dataAvailable: false, mealCount: 0, entryCount: 0, hasPartialNutritionData: false })),
    getWorkouts: vi.fn().mockReturnValue(of({ dataAvailable: false })),
    getBodyProgress: vi.fn().mockReturnValue(of({ dataAvailable: false })),
    getGoals: vi.fn().mockReturnValue(of({ dataAvailable: false })),
    getAdherence: vi.fn().mockReturnValue(of({ dataAvailable: false })),
    getTrends: vi.fn().mockReturnValue(of({ trends: [] })),
    getInsights: vi.fn().mockReturnValue(of({ insights: [] })),
    getOverview: vi.fn(),
    getDashboard: vi.fn()
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [HealthDashboardComponent], providers: [provideRouter([]), { provide: HealthDashboardService, useValue: service }, { provide: AuthService, useValue: { currentUser: () => ({ fullName: 'Health User' }) } }] }).compileComponents();
    fixture = TestBed.createComponent(HealthDashboardComponent); fixture.detectChanges();
  });

  it('loads independent sections without turning missing data into zero', () => {
    expect(service.getNutrition).toHaveBeenCalled(); expect(service.getWorkouts).toHaveBeenCalled(); expect(service.getBodyProgress).toHaveBeenCalled(); expect(service.getGoals).toHaveBeenCalled(); expect(service.getAdherence).toHaveBeenCalled(); expect(service.getTrends).toHaveBeenCalled(); expect(service.getInsights).toHaveBeenCalled(); expect(fixture.componentInstance.nutrition()?.dataAvailable).toBe(false);
  });

  it('keeps other sections when one section fails and changes period', () => {
    service.getNutrition.mockReturnValueOnce(throwError(() => new Error('nutrition error'))); fixture.componentInstance.setPeriod({ period: 'LAST_7_DAYS', timezone: 'Europe/Paris' }); expect(service.getNutrition).toHaveBeenCalledWith(expect.objectContaining({ period: 'LAST_7_DAYS', timezone: 'Europe/Paris' })); expect(service.getWorkouts).toHaveBeenCalled();
  });

  it('selects trend metric', () => { fixture.componentInstance.setMetric('WEIGHT'); expect(fixture.componentInstance.selectedMetric).toBe('WEIGHT'); });
});
