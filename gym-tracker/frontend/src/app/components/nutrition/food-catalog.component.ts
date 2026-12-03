import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { FoodCatalogService } from '../../services/food-catalog.service';
import { CustomFoodService } from '../../services/custom-food.service';
import { ExternalFoodService } from '../../services/external-food.service';
import { FoodImportService } from '../../services/food-import.service';
import { CustomFoodRequest, ExternalFoodDto, FoodDto, FoodSourceType } from '../../models/gym.models';
import { FoodSearchComponent } from './food-search.component';
import { FoodDetailsComponent } from './food-details.component';
import { CustomFoodFormComponent } from './custom-food-form.component';

@Component({
  selector: 'app-food-catalog',
  standalone: true,
  imports: [CommonModule, FormsModule, FoodSearchComponent, FoodDetailsComponent, CustomFoodFormComponent],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Catalogue alimentaire</h1>
          <p class="page-subtitle">Catalogue interne, produits externes Open Food Facts et aliments personnalisés</p>
        </div>
        <button type="button" class="btn btn-primary" (click)="openCreateCustom()">+ Aliment perso</button>
      </div>

      <section class="card search-card">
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
        <label class="inline"><input type="checkbox" [(ngModel)]="includeCustom" (ngModelChange)="includeCustom = $event; load()" /> Inclure mes aliments</label>
        <div class="toolbar">
          <select class="form-control" [(ngModel)]="sort" (ngModelChange)="sort = $event; page.set(0); load()" aria-label="Trier les aliments">
            <option value="name,asc">Nom A-Z</option><option value="name,desc">Nom Z-A</option>
            <option value="createdAt,desc">Ajouts récents</option><option value="updatedAt,desc">Mis à jour</option>
          </select>
          <button type="button" class="btn btn-secondary" (click)="clearFilters()">Réinitialiser</button>
        </div>
      </section>

      <p *ngIf="error()" class="error-banner">{{ error() }}</p>
      <p *ngIf="success()" class="success-banner">{{ success() }}</p>

      <section class="card" *ngIf="showCustom()">
        <app-custom-food-form
          [food]="editingCustom()"
          [saving]="savingCustom()"
          (saved)="saveCustom($event)"
          (cancelled)="closeCustom()">
        </app-custom-food-form>
      </section>

      <div class="results-grid">
        <section class="card">
          <div class="section-header"><h2>Catalogue interne</h2><span>{{ total() }} aliment(s)</span></div>
          <div *ngIf="loading()" class="state">Chargement…</div>
          <div *ngIf="!loading() && foods().length === 0" class="state">Aucun aliment. Utilisez l’externe ou créez un aliment perso.</div>
          <button type="button" class="food-row" *ngFor="let food of foods(); trackBy: trackFood"
                  [class.selected]="selected() === food" (click)="select(food)">
            <strong>{{ food.name }}</strong>
            <span>{{ food.brand || food.category || '' }}</span>
            <small>{{ basisLabel(food.nutritionBasis) }} · {{ sourceLabel(food.sourceType) }}</small>
          </button>
          <div class="pagination">
            <button class="btn btn-secondary btn-sm" [disabled]="page() === 0" (click)="previousPage()">Précédent</button>
            <span>Page {{ page() + 1 }} / {{ totalPages() }}</span>
            <button class="btn btn-secondary btn-sm" [disabled]="page() + 1 >= totalPages()" (click)="nextPage()">Suivant</button>
          </div>
        </section>

        <section class="card" *ngIf="selected() as food">
          <app-food-details [food]="food" [isExternal]="false"></app-food-details>
          <div class="actions" *ngIf="food.sourceType === 'CUSTOM'">
            <button type="button" class="btn btn-secondary" (click)="editCustom(food)">Modifier</button>
            <button type="button" class="btn btn-danger" (click)="deleteCustom(food)">Supprimer</button>
          </div>
        </section>
      </div>

      <section class="card external-card">
        <div class="section-header"><h2>Recherche externe Open Food Facts</h2><span *ngIf="externalLoading()">Chargement…</span></div>
        <p *ngIf="externalError()" class="error-banner">{{ externalError() }}</p>
        <div *ngIf="!externalLoading() && externalResults().length === 0" class="state">Aucun résultat externe. La recherche externe ne modifie pas le catalogue interne.</div>
        <div class="external-grid">
          <article class="external-item" *ngFor="let food of externalResults(); trackBy: trackExternal" (click)="selectExternal(food)">
            <strong>{{ food.name }}</strong>
            <span>{{ food.brand || 'Marque inconnue' }}</span>
            <small>{{ food.barcode || 'Code-barres inconnu' }} · {{ basisLabel(food.nutritionBasis) }}</small>
            <span class="badge" *ngIf="food.alreadyImported">Déjà importé</span>
          </article>
        </div>
        <section class="card" *ngIf="selectedExternal() as external">
          <app-food-details [food]="external" [isExternal]="true" (importRequested)="importExternal($event)"></app-food-details>
          <p *ngIf="external.missingFields.length" class="hint">Champs manquants : {{ external.missingFields.join(', ') }}</p>
          <button type="button" class="btn btn-primary" [disabled]="!canImport(external)" (click)="importExternal(external)">
            {{ external.alreadyImported ? 'Déjà importé' : 'Confirmer l’import' }}
          </button>
        </section>
      </section>
    </div>
  `,
  styles: [`
    .header-section { display:flex; justify-content:space-between; align-items:center; gap:1rem; margin-bottom:1rem; }
    .page-title { margin:0; }.page-subtitle { color:var(--text-muted); }
    .search-card, .card { padding:1rem; margin-bottom:1rem; }.toolbar { display:flex; gap:.5rem; margin-top:.75rem; }
    .inline { display:flex; gap:.4rem; align-items:center; margin-top:.75rem; font-size:.85rem; }
    .results-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(280px,1fr)); gap:1rem; }
    .food-row { display:flex; flex-direction:column; gap:.25rem; width:100%; text-align:left; padding:.7rem; border:1px solid var(--border-color); border-radius:8px; background:transparent; color:inherit; cursor:pointer; }
    .food-row.selected { border-color:var(--primary); }.food-row small { color:var(--text-muted); }
    .pagination { display:flex; justify-content:space-between; align-items:center; gap:.5rem; margin-top:1rem; }
    .section-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:.75rem; }
    .state { padding:1rem; color:var(--text-muted); }.error-banner { color:#f87171; }.success-banner { color:#38bdf8; }.hint { color:var(--text-muted); font-size:.8rem; }
    .external-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(220px,1fr)); gap:.5rem; }
    .external-item { display:flex; flex-direction:column; gap:.25rem; border:1px solid var(--border-color); border-radius:8px; padding:.7rem; cursor:pointer; }
    .external-item small { color:var(--text-muted); }.badge { align-self:flex-start; border:1px solid var(--border-color); border-radius:999px; padding:.1rem .45rem; }
    .actions { display:flex; gap:.5rem; margin-top:.75rem; }
  `]
})
export class FoodCatalogComponent implements OnInit {
  private foodCatalog = inject(FoodCatalogService);
  private customFood = inject(CustomFoodService);
  private externalFood = inject(ExternalFoodService);
  private foodImport = inject(FoodImportService);

  foods = signal<FoodDto[]>([]);
  total = signal(0);
  totalPages = signal(1);
  page = signal(0);
  size = signal(20);
  sort = 'name,asc';
  search = signal('');
  category = signal('');
  brand = signal('');
  barcode = signal('');
  source = signal<FoodSourceType | ''>('');
  includeCustom = true;
  loading = signal(false);
  error = signal<string | null>(null);
  success = signal<string | null>(null);

  selected = signal<FoodDto | null>(null);
  selectedExternal = signal<ExternalFoodDto | null>(null);
  externalResults = signal<ExternalFoodDto[]>([]);
  externalLoading = signal(false);
  externalError = signal<string | null>(null);

  showCustom = signal(false);
  editingCustom = signal<FoodDto | null>(null);
  savingCustom = signal(false);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true); this.error.set(null);
    this.foodCatalog.list({
      page: this.page(), size: this.size(), sort: this.sort,
      search: this.search(), category: this.category(), brand: this.brand(), barcode: this.barcode(),
      source: this.source(), includeCustom: this.includeCustom
    }).subscribe({
      next: result => {
        this.foods.set(result.content); this.total.set(result.totalElements);
        this.totalPages.set(Math.max(1, result.totalPages)); this.loading.set(false);
      },
      error: err => { this.loading.set(false); this.error.set(err?.error?.message || 'Impossible de charger le catalogue.'); }
    });
  }

  setSearch(value: string): void { this.search.set(value); this.page.set(0); this.load(); }
  setCategory(value: string): void { this.category.set(value); this.page.set(0); this.load(); }
  setBrand(value: string): void { this.brand.set(value); this.page.set(0); this.load(); }
  setBarcode(value: string): void { this.barcode.set(value); this.page.set(0); this.load(); }
  setSource(value: FoodSourceType | ''): void { this.source.set(value); this.page.set(0); this.load(); }
  clearFilters(): void { this.search.set(''); this.category.set(''); this.brand.set(''); this.barcode.set(''); this.source.set(''); this.page.set(0); this.load(); }
  previousPage(): void { if (this.page() > 0) { this.page.update(v => v - 1); this.load(); } }
  nextPage(): void { if (this.page() + 1 < this.totalPages()) { this.page.update(v => v + 1); this.load(); } }
  select(food: FoodDto): void { this.selected.set(food); this.selectedExternal.set(null); }
  trackFood(_: number, food: FoodDto): number { return food.id; }
  trackExternal(_: number, food: ExternalFoodDto): string { return `${food.externalProvider}:${food.externalId ?? food.barcode ?? food.name}`; }

  externalSearch(query: string): void {
    if (!query.trim()) return;
    this.externalLoading.set(true); this.externalError.set(null); this.externalResults.set([]); this.selectedExternal.set(null);
    this.externalFood.search(query.trim()).subscribe({
      next: results => { this.externalResults.set(results); this.externalLoading.set(false); },
      error: err => { this.externalLoading.set(false); this.externalError.set(err?.error?.message || 'Fournisseur externe indisponible. Le catalogue interne reste disponible.'); }
    });
  }

  selectExternal(food: ExternalFoodDto): void { this.selectedExternal.set(food); this.selected.set(null); }
  canImport(food: ExternalFoodDto): boolean { return !food.alreadyImported && !!(food.externalId || food.barcode); }

  importExternal(food: ExternalFoodDto): void {
    if (!this.canImport(food)) return;
    this.foodImport.importFood({
      externalProvider: food.externalProvider,
      externalId: food.externalId || food.barcode || '',
      barcode: food.barcode
    }).subscribe({
      next: result => {
        this.success.set(result.duplicate ? 'Cet aliment était déjà importé.' : 'Aliment importé.');
        this.selectedExternal.set(null); this.page.set(0); this.load();
      },
      error: err => this.error.set(err?.error?.message || 'Import externe impossible.')
    });
  }

  openCreateCustom(): void { this.editingCustom.set(null); this.showCustom.set(true); }
  editCustom(food: FoodDto): void { this.editingCustom.set(food); this.showCustom.set(true); }
  closeCustom(): void { this.showCustom.set(false); this.editingCustom.set(null); }

  saveCustom(request: CustomFoodRequest): void {
    this.savingCustom.set(true);
    const id = this.editingCustom()?.id;
    const obs = id ? this.customFood.update(id, request) : this.customFood.create(request);
    obs.subscribe({
      next: () => { this.savingCustom.set(false); this.closeCustom(); this.success.set('Aliment personnalisé sauvegardé.'); this.page.set(0); this.load(); },
      error: err => { this.savingCustom.set(false); this.error.set(err?.error?.message || 'Sauvegarde impossible.'); }
    });
  }

  deleteCustom(food: FoodDto): void {
    if (!confirm('Supprimer cet aliment personnalisé ?')) return;
    this.customFood.delete(food.id).subscribe({
      next: () => { this.selected.set(null); this.success.set('Aliment supprimé.'); this.load(); },
      error: err => this.error.set(err?.error?.message || 'Suppression impossible.')
    });
  }

  sourceLabel(source: FoodSourceType | undefined): string { return source === 'CUSTOM' ? 'Personnalisé' : source === 'EXTERNAL_IMPORTED' ? 'Importé' : 'Interne'; }
  basisLabel(basis: string | undefined): string { return basis === 'PER_100_G' ? 'pour 100 g' : basis === 'PER_100_ML' ? 'pour 100 ml' : basis === 'PER_SERVING' ? 'par portion' : 'base inconnue'; }
}
