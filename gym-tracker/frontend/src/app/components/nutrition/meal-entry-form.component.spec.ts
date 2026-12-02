import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MealEntryFormComponent } from './meal-entry-form.component';
import { FoodEntryService } from '../../services/food-entry.service';
import { FoodCatalogService } from '../../services/food-catalog.service';
import { CustomFoodService } from '../../services/custom-food.service';
import { ExternalFoodService } from '../../services/external-food.service';
import { FoodImportService } from '../../services/food-import.service';
import { MealType } from '../../models/gym.models';

describe('MealEntryFormComponent', () => {
  let fixture: ComponentFixture<MealEntryFormComponent>;
  let service: { addEntry: ReturnType<typeof vi.fn>; updateEntry: ReturnType<typeof vi.fn> };
  beforeEach(async () => {
    service = { addEntry: vi.fn().mockReturnValue(of({ id: 1 })), updateEntry: vi.fn().mockReturnValue(of({ id: 1 })) };
    await TestBed.configureTestingModule({ imports: [MealEntryFormComponent], providers: [
      { provide: FoodEntryService, useValue: service }, { provide: FoodCatalogService, useValue: { list: vi.fn().mockReturnValue(of({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 })) } },
      { provide: CustomFoodService, useValue: { create: vi.fn() } }, { provide: ExternalFoodService, useValue: {} }, { provide: FoodImportService, useValue: {} }
    ] }).compileComponents(); fixture = TestBed.createComponent(MealEntryFormComponent); fixture.componentInstance.mealId = 1; fixture.detectChanges();
  });

  it('adds selected food with backend quantity/unit', () => { fixture.componentInstance.chooseFood({ id: 2, name: 'Poulet', nutritionBasis: 'PER_100_G', sourceType: 'INTERNAL', referenceUnit: 'g' }); fixture.componentInstance.save({ quantity: 150, unit: 'g' }); expect(service.addEntry).toHaveBeenCalledWith(1, { foodId: 2, quantity: 150, unit: 'g' }); expect(MealType.LUNCH).toBe('LUNCH'); });
});
