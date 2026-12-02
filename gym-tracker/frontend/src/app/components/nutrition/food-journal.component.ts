import { Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { MealLogDto, MealType } from '../../models/gym.models';
import { MealLogService } from '../../services/meal-log.service';
import { MealFormComponent } from './meal-form.component';
import { MealListComponent } from './meal-list.component';

@Component({
  selector: 'app-food-journal',
  standalone: true,
  imports: [CommonModule, FormsModule, MealFormComponent, MealListComponent],
  template: `
    <section class="food-journal" aria-label="Journal alimentaire">
      <div class="journal-head">
        <h2>Journal des repas</h2>
        <label>Type <select [(ngModel)]="mealType" (ngModelChange)="mealType = $event; page = 0; load()" aria-label="Filtrer par type">
          <option value="">Tous</option><option [ngValue]="MealType.BREAKFAST">Petit-déjeuner</option><option [ngValue]="MealType.LUNCH">Déjeuner</option>
          <option [ngValue]="MealType.DINNER">Dîner</option><option [ngValue]="MealType.SNACK">Collation</option>
        </select></label>
      </div>
      <app-meal-form *ngIf="showForm()" [initialMealType]="mealType || MealType.BREAKFAST" [initialMealDate]="mealDate" (saved)="onSaved()" (cancelled)="showForm.set(false)"></app-meal-form>
      <button *ngIf="!showForm()" type="button" class="btn btn-primary" (click)="showForm.set(true)">+ Nouveau repas</button>
      <p *ngIf="loading()" class="state" aria-live="polite">Chargement…</p>
      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
      <app-meal-list [meals]="meals()" (opened)="open($event)" (edit)="open($event)" (remove)="remove($event)"></app-meal-list>
      <div class="pagination">
        <button type="button" class="btn btn-secondary btn-sm" [disabled]="page === 0" (click)="previousPage()">Précédent</button>
        <span>Page {{ page + 1 }} / {{ totalPages() }}</span>
        <button type="button" class="btn btn-secondary btn-sm" [disabled]="page + 1 >= totalPages()" (click)="nextPage()">Suivant</button>
      </div>
    </section>
  `,
  styles: [`.food-journal { display:flex; flex-direction:column; gap:.75rem; } .journal-head { display:flex; justify-content:space-between; align-items:center; gap:.5rem; flex-wrap:wrap; } .pagination { display:flex; justify-content:space-between; align-items:center; } .state { color:var(--text-muted); } .error { color:#f87171; }`]
})
export class FoodJournalComponent implements OnInit, OnChanges {
  private mealLogService = inject(MealLogService);
  private router = inject(Router);

  @Input() mealDate = '';
  @Input() mealType: MealType | '' = '';
  @Input() pageSize = 20;
  @Output() changed = new EventEmitter<void>();

  MealType = MealType;
  meals = signal<MealLogDto[]>([]);
  totalPages = signal(1);
  page = 0;
  loading = signal(false);
  error = signal<string | null>(null);
  showForm = signal(false);

  ngOnInit(): void { this.load(); }
  ngOnChanges(changes: SimpleChanges): void { if (changes['mealDate']) { this.page = 0; this.load(); } }

  load(): void {
    this.loading.set(true); this.error.set(null);
    this.mealLogService.getMeals({ date: this.mealDate, mealType: this.mealType, page: this.page, size: this.pageSize }).subscribe({
      next: result => { this.meals.set(result.content); this.totalPages.set(Math.max(1, result.totalPages)); this.loading.set(false); },
      error: () => { this.loading.set(false); this.error.set('Impossible de charger le journal.'); }
    });
  }

  onSaved(): void { this.showForm.set(false); this.page = 0; this.load(); this.changed.emit(); }
  open(meal: MealLogDto): void { void this.router.navigate(['/nutrition/tracking/meals', meal.id]); }
  previousPage(): void { if (this.page > 0) { this.page--; this.load(); } }
  nextPage(): void { if (this.page + 1 < this.totalPages()) { this.page++; this.load(); } }

  remove(meal: MealLogDto): void {
    if (!confirm('Supprimer ce repas et ses aliments ?')) return;
    this.mealLogService.deleteMeal(meal.id).subscribe({
      next: () => { this.page = 0; this.load(); this.changed.emit(); },
      error: () => this.error.set('Suppression du repas impossible. Réessayez.')
    });
  }
}
