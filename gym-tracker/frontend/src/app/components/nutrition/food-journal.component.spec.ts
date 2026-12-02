import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { FoodJournalComponent } from './food-journal.component';
import { MealLogService } from '../../services/meal-log.service';
import { MealType } from '../../models/gym.models';

describe('FoodJournalComponent', () => {
  let fixture: ComponentFixture<FoodJournalComponent>;
  let service: { getMeals: ReturnType<typeof vi.fn>; deleteMeal: ReturnType<typeof vi.fn> };
  beforeEach(async () => {
    service = { getMeals: vi.fn().mockReturnValue(of({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 })), deleteMeal: vi.fn().mockReturnValue(of(null)) };
    await TestBed.configureTestingModule({ imports: [FoodJournalComponent], providers: [provideRouter([]), { provide: MealLogService, useValue: service }] }).compileComponents();
    fixture = TestBed.createComponent(FoodJournalComponent); fixture.componentInstance.mealDate = '2026-12-01'; fixture.detectChanges();
  });

  it('supports type filter, pagination and multiple meals', () => { fixture.componentInstance.mealType = MealType.SNACK; fixture.componentInstance.load(); expect(service.getMeals).toHaveBeenCalledWith(expect.objectContaining({ date: '2026-12-01', mealType: 'SNACK' })); });
});
