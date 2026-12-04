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
        <input class="form-control" type="search" aria-label="Search for a food" placeholder="Search for a food…"
               [(ngModel)]="search" name="search" (ngModelChange)="searchChange.emit($event)" />
        <button type="button" class="btn btn-primary" (click)="searchChange.emit(search)">
          <i class="fa-solid fa-magnifying-glass"></i> Search
        </button>
        <button type="button" class="btn btn-secondary" (click)="externalSearchRequested.emit(search)">
          <i class="fa-solid fa-globe"></i> External
        </button>
      </div>
      <div class="filters">
        <input class="form-control" aria-label="Category" placeholder="Category" [(ngModel)]="category" name="category"
               (ngModelChange)="categoryChange.emit($event)" />
        <input class="form-control" aria-label="Brand" placeholder="Brand" [(ngModel)]="brand" name="brand"
               (ngModelChange)="brandChange.emit($event)" />
        <input class="form-control" aria-label="Barcode" placeholder="Barcode" [(ngModel)]="barcode" name="barcode"
               (ngModelChange)="barcodeChange.emit($event)" />
        <select class="form-control" [(ngModel)]="source" name="source" aria-label="Food source" (ngModelChange)="sourceChange.emit($event)">
          <option value="">All sources</option>
          <option value="INTERNAL">Internal</option>
          <option value="EXTERNAL_IMPORTED">Imported</option>
          <option value="CUSTOM">Custom</option>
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
