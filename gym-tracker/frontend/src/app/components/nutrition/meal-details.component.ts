import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MealLogDto } from '../../models/gym.models';
import { MealLogService } from '../../services/meal-log.service';
import { MealFormComponent } from './meal-form.component';
import { MealEntryListComponent } from './meal-entry-list.component';
import { MealEntryFormComponent } from './meal-entry-form.component';

@Component({
  selector: 'app-meal-details',
  standalone: true,
  imports: [CommonModule, RouterLink, MealFormComponent, MealEntryListComponent, MealEntryFormComponent],
  template: `
    <div class="container">
      <a routerLink="/nutrition/tracking" class="btn btn-secondary">← Suivi alimentaire</a>
      <p *ngIf="loading()" class="state" aria-live="polite">Chargement…</p>
      <p *ngIf="error()" class="error" role="alert">{{ error() }}</p>
      <div *ngIf="conflict()" class="conflict" role="alert">Conflit : rechargez les données avant de réessayer. <button class="btn btn-secondary btn-sm" (click)="reload()">Recharger</button></div>

      <section *ngIf="meal() as current" class="card">
        <h1>{{ typeLabel(current.mealType) }}</h1>
        <p>{{ current.mealDate }} <span *ngIf="current.mealTime"> · {{ current.mealTime }}</span></p>
        <app-meal-form [meal]="current" [mealId]="current.id" (saved)="onMealSaved($event)" (cancelled)="reload()" (conflict)="conflict.set(true)"></app-meal-form>
        <h2>Aliments</h2>
        <app-meal-entry-list [mealId]="current.id" [entries]="current.entries" (changed)="reload()"></app-meal-entry-list>
        <app-meal-entry-form *ngIf="showEntryForm()" [mealId]="current.id" (saved)="showEntryForm.set(false); reload()" (cancelled)="showEntryForm.set(false)"></app-meal-entry-form>
        <button type="button" class="btn btn-primary" (click)="showEntryForm.set(!showEntryForm())">{{ showEntryForm() ? 'Annuler' : 'Ajouter un aliment' }}</button>
      </section>
    </div>
  `,
  styles: [`.card { display:flex; flex-direction:column; gap:1rem; margin-top:1rem; } .state { padding:1rem; } .error { color:#f87171; } .conflict { color:#fbbf24; padding:.75rem; border:1px solid #fbbf24; border-radius:8px; }`]
})
export class MealDetailsComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private mealLogService = inject(MealLogService);

  meal = signal<MealLogDto | null>(null);
  loading = signal(false);
  error = signal<string | null>(null);
  conflict = signal(false);
  showEntryForm = signal(false);
  mealId = signal<number | null>(null);

  ngOnInit(): void {
    this.route.paramMap.pipe(takeUntilDestroyed()).subscribe(params => {
      const id = Number(params.get('mealId'));
      this.mealId.set(Number.isFinite(id) ? id : null);
      this.reload();
    });
  }

  reload(): void {
    const id = this.mealId();
    if (id == null) { this.error.set('Identifiant du repas invalide.'); return; }
    this.loading.set(true); this.error.set(null); this.conflict.set(false);
    this.mealLogService.getMeal(id).subscribe({
      next: meal => { this.meal.set(meal); this.loading.set(false); },
      error: err => { this.loading.set(false); this.meal.set(null); this.error.set(errorMessage(err, 'Repas introuvable.')); }
    });
  }

  onMealSaved(meal: MealLogDto): void { this.meal.set(meal); this.reload(); }

  typeLabel(type: string): string { return ({ BREAKFAST: 'Petit-déjeuner', LUNCH: 'Déjeuner', DINNER: 'Dîner', SNACK: 'Collation' })[type] ?? type; }
}

function errorMessage(err: unknown, fallback: string): string {
  return (err as { error?: { message?: string } })?.error?.message || fallback;
}
