import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { FoodCatalogComponent } from './food-catalog.component';
import { FoodCatalogService } from '../../services/food-catalog.service';
import { CustomFoodService } from '../../services/custom-food.service';
import { ExternalFoodService } from '../../services/external-food.service';
import { FoodImportService } from '../../services/food-import.service';
import { ExternalFoodDto, FoodDto } from '../../models/gym.models';

describe('FoodCatalogComponent', () => {
  let fixture: ComponentFixture<FoodCatalogComponent>;
  let component: FoodCatalogComponent;
  let catalog: { list: ReturnType<typeof vi.fn> };
  let custom: { create: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn>; delete: ReturnType<typeof vi.fn> };
  let external: { search: ReturnType<typeof vi.fn>; findByBarcode: ReturnType<typeof vi.fn> };
  let importer: { importFood: ReturnType<typeof vi.fn> };

  const food: FoodDto = { id: 1, name: 'Pomme', nutritionBasis: 'UNKNOWN', sourceType: 'INTERNAL', referenceUnit: 'g' };
  const externalFood: ExternalFoodDto = {
    externalProvider: 'OPEN_FOOD_FACTS', externalId: '12345678', name: 'Nutella', barcode: '12345678',
    nutritionBasis: 'UNKNOWN', referenceUnit: 'g', nutrition: {}, missingFields: [], alreadyImported: false
  };

  beforeEach(async () => {
    catalog = { list: vi.fn().mockReturnValue(of({ content: [food], totalElements: 1, totalPages: 1, number: 0, size: 20 })) };
    custom = { create: vi.fn().mockReturnValue(of(food)), update: vi.fn().mockReturnValue(of(food)), delete: vi.fn().mockReturnValue(of(null)) };
    external = { search: vi.fn().mockReturnValue(of([externalFood])), findByBarcode: vi.fn() };
    importer = { importFood: vi.fn().mockReturnValue(of({ food, duplicate: false, message: 'ok' })) };

    await TestBed.configureTestingModule({
      imports: [FoodCatalogComponent],
      providers: [
        { provide: FoodCatalogService, useValue: catalog },
        { provide: CustomFoodService, useValue: custom },
        { provide: ExternalFoodService, useValue: external },
        { provide: FoodImportService, useValue: importer }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(FoodCatalogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('loads internal catalog, exposes loading/empty states and filters', () => {
    expect(catalog.list).toHaveBeenCalled();
    expect(component.foods()).toEqual([food]);
    component.setSearch('Pomme'); component.setCategory('fruit'); component.setBrand('Marque'); component.setSource('INTERNAL');
    expect(component.search()).toBe('Pomme'); expect(component.category()).toBe('fruit'); expect(component.brand()).toBe('Marque'); expect(component.source()).toBe('INTERNAL');
    expect(component.loading()).toBe(false);
  });

  it('searches external results separately and confirms explicit import', () => {
    component.externalSearch('Nutella');
    expect(external.search).toHaveBeenCalledWith('Nutella');
    expect(component.externalResults()).toEqual([externalFood]);
    component.selectExternal(externalFood);
    component.importExternal(externalFood);
    expect(importer.importFood).toHaveBeenCalledWith({ externalProvider: 'OPEN_FOOD_FACTS', externalId: '12345678', barcode: '12345678' });
  });

  it('handles external provider errors without losing internal catalog', () => {
    external.search.mockReturnValue(throwError(() => ({ error: { message: 'down' } })));
    component.externalSearch('x');
    expect(component.externalError()).toContain('down'); expect(component.foods()).toEqual([food]);
  });

  it('creates custom food, manages loading and errors', () => {
    component.openCreateCustom();
    component.saveCustom({ name: 'Perso', referenceUnit: 'g', nutritionBasis: 'UNKNOWN' });
    expect(custom.create).toHaveBeenCalled(); expect(component.savingCustom()).toBe(false); expect(component.showCustom()).toBe(false);
  });

  it('supports custom edit/delete', () => {
    const customFood: FoodDto = { ...food, sourceType: 'CUSTOM', ownerUserId: 1 };
    component.editCustom(customFood); expect(component.editingCustom()).toEqual(customFood);
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    component.deleteCustom(customFood);
    expect(custom.delete).toHaveBeenCalledWith(customFood.id);
  });
});
