import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MealLogDto } from '../../models/gym.models';
import { MealCardComponent } from './meal-card.component';

@Component({
  selector: 'app-meal-list',
  standalone: true,
  imports: [CommonModule, MealCardComponent],
  template: `
    <div class="meal-list">
      <p *ngIf="!meals.length" class="empty">Aucun repas. Ajoutez votre premier repas.</p>
      <app-meal-card *ngFor="let meal of meals; trackBy: trackMeal" [meal]="meal" (opened)="opened.emit($event)" (edit)="edit.emit($event)" (remove)="remove.emit($event)"></app-meal-card>
    </div>
  `,
  styles: [`.meal-list { display:grid; gap:.75rem; } .empty { color:var(--text-muted); padding:.75rem; }`]
})
export class MealListComponent {
  @Input() meals: MealLogDto[] = [];
  @Output() opened = new EventEmitter<MealLogDto>();
  @Output() edit = new EventEmitter<MealLogDto>();
  @Output() remove = new EventEmitter<MealLogDto>();
  trackMeal(_: number, meal: MealLogDto): number { return meal.id; }
}
