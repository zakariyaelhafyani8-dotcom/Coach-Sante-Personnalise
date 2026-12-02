import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NutritionHistoryDto } from '../../models/gym.models';

@Component({
  selector: 'app-nutrition-day-details',
  standalone: true,
  imports: [CommonModule],
  template: `
    <section *ngIf="day" class="day-details">
      <h3>{{ day.date }}</h3>
      <div class="totals"><span>{{ day.mealCount }} repas</span><span>{{ day.entryCount }} aliment(s)</span><span>{{ format(day.calories) }} kcal</span><span>P {{ format(day.proteinG) }}g</span><span>C {{ format(day.carbohydratesG) }}g</span><span>L {{ format(day.fatG) }}g</span><span>F {{ format(day.fiberG) }}g</span></div>
      <p *ngIf="day.hasPartialNutritionData">Données nutritionnelles partielles ou inconnues.</p>
    </section>
  `,
  styles: [`.day-details { padding:.75rem; border:1px solid var(--border-color); border-radius:8px; } .totals { display:flex; flex-wrap:wrap; gap:.6rem; font-size:.85rem; }`]
})
export class NutritionDayDetailsComponent {
  @Input() day: NutritionHistoryDto | null = null;
  format(value: number | null | undefined): string { return value === null || value === undefined ? '—' : `${Math.round(value * 100) / 100}`; }
}
