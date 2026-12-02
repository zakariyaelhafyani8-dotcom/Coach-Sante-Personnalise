import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { NutritionHistoryComponent } from './nutrition-history.component';
import { NutritionHistoryService } from '../../services/nutrition-history.service';
import { MealLogService } from '../../services/meal-log.service';

describe('NutritionHistoryComponent', () => {
  let fixture: ComponentFixture<NutritionHistoryComponent>; let history: { getHistory: ReturnType<typeof vi.fn> };
  beforeEach(async () => { history = { getHistory: vi.fn().mockReturnValue(of({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 })) }; await TestBed.configureTestingModule({ imports: [NutritionHistoryComponent], providers: [provideRouter([]), { provide: NutritionHistoryService, useValue: history }, { provide: MealLogService, useValue: { getMeals: vi.fn().mockReturnValue(of({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 })) } }] }).compileComponents(); fixture = TestBed.createComponent(NutritionHistoryComponent); fixture.detectChanges(); });
  it('supports periods and custom dates', () => { const c = fixture.componentInstance; c.period = 'CUSTOM'; c.from = '2026-11-01'; c.to = '2026-12-01'; c.load(); expect(history.getHistory).toHaveBeenCalledWith(expect.objectContaining({ period: 'CUSTOM', from: '2026-11-01', to: '2026-12-01' })); });
});
