import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { RecommendationConversionComponent } from './recommendation-conversion.component';
import { NutritionService } from '../../services/nutrition.service';
import { RecommendationConversionService } from '../../services/recommendation-conversion.service';
import { FoodCatalogService } from '../../services/food-catalog.service';
import { MealType } from '../../models/gym.models';

describe('RecommendationConversionComponent', () => {
  let fixture: ComponentFixture<RecommendationConversionComponent>; let conversion: { convertFromRecommendation: ReturnType<typeof vi.fn> };
  beforeEach(async () => { conversion = { convertFromRecommendation: vi.fn().mockReturnValue(of({ id: 1 })) }; await TestBed.configureTestingModule({ imports: [RecommendationConversionComponent], providers: [{ provide: NutritionService, useValue: { getPlans: vi.fn().mockReturnValue(of([])) } }, { provide: RecommendationConversionService, useValue: conversion }, { provide: FoodCatalogService, useValue: { list: vi.fn().mockReturnValue(of({ content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 })) } }] }).compileComponents(); fixture = TestBed.createComponent(RecommendationConversionComponent); fixture.detectChanges(); });
  it('never converts without explicit confirmation and quantity', () => { const c = fixture.componentInstance; c.planId = 1; c.selectedMealId = 2; c.foodId = 3; c.quantity = 150; c.mealType = MealType.LUNCH; expect(c.canConvert()).toBe(false); c.confirmed = true; expect(c.canConvert()).toBe(true); c.convert(); expect(conversion.convertFromRecommendation).toHaveBeenCalledWith(expect.objectContaining({ confirmed: true, recommendationId: 1, entries: [{ mealItemId: 2, foodId: 3, quantity: 150, unit: 'g' }] })); });
});
