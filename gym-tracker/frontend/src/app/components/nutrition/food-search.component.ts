import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { FoodSourceType } from '../../models/gym.models';

@Component({
  selector: 'app-food-search',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="search-box">
      <div class="search-row">
        <input class="form-control" type="search" aria-label="Rechercher un aliment" placeholder="Rechercher un aliment…"
               [(ngModel)]="search" name="search" (ngModelChange)="searchChange.emit($event)" />
        <button type="button" class="btn btn-primary" (click)="searchChange.emit(search)">
          <i class="fa-solid fa-magnifying-glass"></i> Chercher
        </button>
        <button type="button" class="btn btn-secondary" (click)="externalSearchRequested.emit(search)">
          <i class="fa-solid fa-globe"></i> Externe
        </button>
      </div>
      <div class="filters">
        <input class="form-control" aria-label="Catégorie" placeholder="Catégorie" [(ngModel)]="category" name="category"
               (ngModelChange)="categoryChange.emit($event)" />
        <input class="form-control" aria-label="Marque" placeholder="Marque" [(ngModel)]="brand" name="brand"
               (ngModelChange)="brandChange.emit($event)" />
        <input class="form-control" aria-label="Code-barres" placeholder="Code-barres" [(ngModel)]="barcode" name="barcode"
               (ngModelChange)="barcodeChange.emit($event)" />
        <select class="form-control" [(ngModel)]="source" name="source" aria-label="Source des aliments" (ngModelChange)="sourceChange.emit($event)">
          <option value="">Toutes sources</option>
          <option value="INTERNAL">Interne</option>
          <option value="EXTERNAL_IMPORTED">Importé</option>
          <option value="CUSTOM">Personnalisé</option>
        </select>
      </div>
    </div>
  `,
  styles: [`
    .search-box { display: flex; flex-direction: column; gap: .75rem; }
    .search-row { display: flex; gap: .5rem; flex-wrap: wrap; }
    .search-row input { flex: 1; min-width: 180px; }
    .filters { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: .5rem; }
  `]
})
export class FoodSearchComponent {
  @Input() search = '';
  @Input() category = '';
  @Input() brand = '';
  @Input() barcode = '';
  @Input() source: FoodSourceType | '' = '';

  @Output() searchChange = new EventEmitter<string>();
  @Output() categoryChange = new EventEmitter<string>();
  @Output() brandChange = new EventEmitter<string>();
  @Output() barcodeChange = new EventEmitter<string>();
  @Output() sourceChange = new EventEmitter<FoodSourceType | ''>();
  @Output() externalSearchRequested = new EventEmitter<string>();
}
