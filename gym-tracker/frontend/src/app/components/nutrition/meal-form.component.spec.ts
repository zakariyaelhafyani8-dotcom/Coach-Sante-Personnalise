import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MealFormComponent } from './meal-form.component';
import { MealLogService } from '../../services/meal-log.service';
import { MealType } from '../../models/gym.models';

describe('MealFormComponent', () => {
  let fixture: ComponentFixture<MealFormComponent>;
  let service: { createMeal: ReturnType<typeof vi.fn>; updateMeal: ReturnType<typeof vi.fn> };
  beforeEach(async () => { service = { createMeal: vi.fn().mockReturnValue(of({ id: 1 })), updateMeal: vi.fn().mockReturnValue(of({ id: 1 })) }; await TestBed.configureTestingModule({ imports: [MealFormComponent], providers: [{ provide: MealLogService, useValue: service }] }).compileComponents(); fixture = TestBed.createComponent(MealFormComponent); fixture.detectChanges(); });
  it('creates meal preserving type/date/time/notes', () => { const c = fixture.componentInstance; c.mealType = MealType.DINNER; c.mealDate = '2026-12-01'; c.mealTime = '19:30'; c.notes = 'note'; c.save(); expect(service.createMeal).toHaveBeenCalledWith(expect.objectContaining({ mealType: 'DINNER', mealDate: '2026-12-01', mealTime: '19:30:00', notes: 'note', entries: [] })); });
});
