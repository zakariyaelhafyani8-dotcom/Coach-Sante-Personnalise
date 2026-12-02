import { ComponentFixture, TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { CustomFoodFormComponent } from './custom-food-form.component';
import { FoodDto } from '../../models/gym.models';

describe('CustomFoodFormComponent', () => {
  let fixture: ComponentFixture<CustomFoodFormComponent>;
  let component: CustomFoodFormComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [CustomFoodFormComponent] }).compileComponents();
    fixture = TestBed.createComponent(CustomFoodFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('emits complete custom food without inventing unknown nutrients', () => {
    const emitted = vi.spyOn(component.saved, 'emit');
    component.model.name = ' Fèves maison '; component.model.nutritionBasis = 'UNKNOWN';
    component.submit();
    expect(emitted).toHaveBeenCalledWith(expect.objectContaining({ name: 'Fèves maison', nutritionBasis: 'UNKNOWN', calories: undefined, proteinG: undefined }));
  });

  it('populates edit form from existing custom food', () => {
    const food: FoodDto = {
      id: 9, name: 'Perso', nutritionBasis: 'PER_100_G', sourceType: 'CUSTOM', referenceUnit: 'g',
      caloriesPer100g: 180, proteinPer100g: 10, carbohydratesPer100g: 12, fatPer100g: 5, fiberPer100g: 8,
      sugarPer100g: 1, saturatedFatPer100g: 0, sodiumPer100g: 300, servingGrams: 150
    };
    component.food = food;
    expect(component.editingId).toBe(9); expect(component.model.calories).toBe(180); expect(component.model.servingAmount).toBe(150);
  });
});
