import { Component, EventEmitter, Input, OnInit, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FoodDto, FoodSourceType } from '../../models/gym.models';
import { FoodCatalogService } from '../../services/food-catalog.service';
import { CustomFoodService } from '../../services/custom-food.service';
import { ExternalFoodService } from '../../services/external-food.service';
import { FoodImportService } from '../../services/food-import.service';
import { CustomFoodRequest, ExternalFoodDto } from '../../models/gym.models';
import { FoodSearchComponent } from './food-search.component';
import { FoodDetailsComponent } from './food-details.component';
import { CustomFoodFormComponent } from './custom-food-form.component';

@Component({
  selector: 'app-food-selector',
  standalone: true,
  imports: [CommonModule, FoodSearchComponent, FoodDetailsComponent, CustomFoodFormComponent],
  template: `
    <section class="food-selector" aria-label="Choisir un aliment">
      <app-food-search
        [search]="search()"
        [category]="category()"
        [brand]="brand()"
        [barcode]="barcode()"
        [source]="source()"
        (searchChange)="setSearch($event)"
        (categoryChange)="setCategory($event)"
        (brandChange)="setBrand($event)"
        (barcodeChange)="setBarcode($event)"
        (sourceChange)="setSource($event)"
        (externalSearchRequested)="externalSearch($event)">
      </app-food-search>

      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
      <div *ngIf="loading()" class="state" aria-live="polite">Chargement des aliments…</div>
      <div *ngIf="!loading() && foods().length === 0" class="state">Aucun aliment. Créez un aliment perso ou recherchez en externe.</div>

      <div class="food-list" *ngIf="!loading() && foods().length">
        <button type="button" class="food-choice" *ngFor="let food of foods(); trackBy: trackFood"
                (click)="choose(food)" [attr.aria-label]="'Choisir ' + food.name">
          <strong>{{ food.name }}</strong>
          <span>{{ food.brand || food.category || '—' }}</span>
          <small>{{ basisLabel(food.nutritionBasis) }} · {{ sourceLabel(food.sourceType) }}</small>
        </button>
      </div>

      <div class="pagination">
        <button type="button" class="btn btn-secondary btn-sm" [disabled]="page() === 0" (click)="previousPage()">Précédent</button>
        <span>Page {{ page() + 1 }} / {{ totalPages() }}</span>
        <button type="button" class="btn btn-secondary btn-sm" [disabled]="page() + 1 >= totalPages()" (click)="nextPage()">Suivant</button>
      </div>

      <button type="button" class="btn btn-secondary" (click)="showCustom.set(!showCustom())">+ Aliment perso</button>
      <section *ngIf="showCustom()" class="custom-panel">
        <app-custom-food-form [saving]="savingCustom()" (saved)="saveCustom($event)" (cancelled)="showCustom.set(false)"></app-custom-food-form>
      </section>

      <section *ngIf="externalResults().length || externalError()" class="external-panel" aria-label="Résultats externes">
        <p *ngIf="externalError()" class="error" role="alert">{{ externalError() }}</p>
        <div *ngFor="let external of externalResults(); trackBy: trackExternal" class="food-choice external-choice">
          <strong>{{ external.name }}</strong><span>{{ external.brand || 'Marque inconnue' }}</span>
          <small>{{ external.barcode || 'Code-barres inconnu' }}</small>
          <app-food-details [food]="external" [isExternal]="true" (importRequested)="importExternal($event)"></app-food-details>
        </div>
      </section>
    </section>
  `,
  styles: [`
    .food-selector { display:flex; flex-direction:column; gap:.7rem; }
    .food-list { display:flex; flex-direction:column; gap:.4rem; max-height:320px; overflow:auto; }
    .food-choice { display:flex; flex-direction:column; gap:.2rem; width:100%; text-align:left; padding:.65rem; border:1px solid var(--border-color); border-radius:8px; background:var(--bg-card); color:inherit; cursor:pointer; }
    .food-choice small,.food-choice span { color:var(--text-muted); }
    .pagination { display:flex; align-items:center; justify-content:space-between; gap:.5rem; }
    .custom-panel,.external-panel { padding:.75rem; border:1px solid var(--border-color); border-radius:8px; }
    .state { padding:.75rem; color:var(--text-muted); }.error { color:#f87171; }
  `]
})
export class FoodSelectorComponent implements OnInit {
  private foodCatalog = inject(FoodCatalogService);
  private customFood = inject(CustomFoodService);
  private externalFood = inject(ExternalFoodService);
  private foodImport = inject(FoodImportService);

  @Input() autoSelectOnCreate = false;
  @Output() selected = new EventEmitter<FoodDto>();
  @Output() cancelled = new EventEmitter<void>();

  foods = signal<FoodDto[]>([]);
  totalPages = signal(1);
  page = signal(0);
  search = signal('');
  category = signal('');
  brand = signal('');
  barcode = signal('');
  source = signal<FoodSourceType | ''>('');
  loading = signal(false);
  error = signal<string | null>(null);
  externalResults = signal<ExternalFoodDto[]>([]);
  externalError = signal<string | null>(null);
  showCustom = signal(false);
  savingCustom = signal(false);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true); this.error.set(null);
    this.foodCatalog.list({ page: this.page(), size: 20, search: this.search(), category: this.category(), brand: this.brand(), barcode: this.barcode(), source: this.source(), includeCustom: true })
      .subscribe({
        next: result => { this.foods.set(result.content); this.totalPages.set(Math.max(1, result.totalPages)); this.loading.set(false); },
        error: () => { this.loading.set(false); this.error.set('Impossible de charger le catalogue.'); }
      });
  }

  setSearch(value: string): void { this.search.set(value); this.page.set(0); this.load(); }
  setCategory(value: string): void { this.category.set(value); this.page.set(0); this.load(); }
  setBrand(value: string): void { this.brand.set(value); this.page.set(0); this.load(); }
  setBarcode(value: string): void { this.barcode.set(value); this.page.set(0); this.load(); }
  setSource(value: FoodSourceType | ''): void { this.source.set(value); this.page.set(0); this.load(); }
  previousPage(): void { if (this.page() > 0) { this.page.update(v => v - 1); this.load(); } }
  nextPage(): void { if (this.page() + 1 < this.totalPages()) { this.page.update(v => v + 1); this.load(); } }
  choose(food: FoodDto): void { this.selected.emit(food); }
  trackFood(_: number, food: FoodDto): number { return food.id; }
  trackExternal(_: number, food: ExternalFoodDto): string { return `${food.externalProvider}:${food.externalId ?? food.barcode ?? food.name}`; }

  externalSearch(query: string): void {
    if (!query.trim()) return;
    this.externalError.set(null);
    this.externalFood.search(query.trim()).subscribe({
      next: results => this.externalResults.set(results),
      error: () => { this.externalResults.set([]); this.externalError.set('Fournisseur externe indisponible. Le catalogue interne reste disponible.'); }
    });
  }

  importExternal(food: ExternalFoodDto): void {
    if (food.alreadyImported || !(food.externalId || food.barcode)) { this.externalError.set('Import impossible : identifiant externe manquant.'); return; }
    this.foodImport.importFood({ externalProvider: food.externalProvider, externalId: food.externalId || food.barcode || '', barcode: food.barcode }).subscribe({
      next: result => { this.externalResults.set([]); this.page.set(0); this.load(); if (this.autoSelectOnCreate) this.selected.emit(result.food); },
      error: () => this.externalError.set('Import externe impossible.')
    });
  }

  saveCustom(request: CustomFoodRequest): void {
    this.savingCustom.set(true);
    this.customFood.create(request).subscribe({
      next: created => { this.savingCustom.set(false); this.showCustom.set(false); this.page.set(0); this.load(); if (this.autoSelectOnCreate) this.selected.emit(created); },
      error: () => { this.savingCustom.set(false); this.error.set('Création de l’aliment perso impossible.'); }
    });
  }

  sourceLabel(source: FoodSourceType | undefined): string { return source === 'CUSTOM' ? 'Personnalisé' : source === 'EXTERNAL_IMPORTED' ? 'Importé' : 'Interne'; }
  basisLabel(basis: string | undefined): string { return basis === 'PER_100_G' ? '100 g' : basis === 'PER_100_ML' ? '100 ml' : basis === 'PER_SERVING' ? 'portion' : 'base inconnue'; }
}
