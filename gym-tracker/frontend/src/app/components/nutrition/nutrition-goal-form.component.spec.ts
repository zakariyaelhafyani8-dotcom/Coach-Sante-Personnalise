import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { NutritionGoalFormComponent } from './nutrition-goals.component';
import { NutritionGoalService } from '../../services/nutrition-goal.service';

describe('NutritionGoalFormComponent', () => {
  let fixture: ComponentFixture<NutritionGoalFormComponent>;
  let service: { updateGoals: ReturnType<typeof vi.fn> };
  beforeEach(async () => { service = { updateGoals: vi.fn().mockReturnValue(of({})) }; await TestBed.configureTestingModule({ imports: [NutritionGoalFormComponent], providers: [{ provide: NutritionGoalService, useValue: service }] }).compileComponents(); fixture = TestBed.createComponent(NutritionGoalFormComponent); fixture.detectChanges(); });
  it('saves known nullable goals', () => { fixture.componentInstance.model = { dailyCalories: 2000, proteinGoal: 140, carbohydrateGoal: undefined, fatGoal: null, fiberGoal: 30 }; fixture.componentInstance.save(); expect(service.updateGoals).toHaveBeenCalledWith(expect.objectContaining({ dailyCalories: 2000, proteinGoal: 140, fiberGoal: 30 })); });
});
