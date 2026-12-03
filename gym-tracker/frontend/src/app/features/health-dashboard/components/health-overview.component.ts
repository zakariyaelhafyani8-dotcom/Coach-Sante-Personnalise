import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { HealthAdherenceDto, HealthBodyProgressDto, HealthGoalsSummaryDto, HealthNutritionSummaryDto, HealthWorkoutSummaryDto } from '../models/health-dashboard.models';
import { HealthMetricCardComponent } from './health-metric-card.component';

@Component({
  selector: 'app-health-overview', standalone: true, imports: [CommonModule, RouterLink, HealthMetricCardComponent],
  template: `<section class="overview" aria-label="Health overview"><app-health-metric-card label="Calories consumed" [valueText]="num(nutrition?.calories)" unit=" kcal" [meta]="nutrition?.dataAvailable ? nutrition?.mealCount + ' meals · ' + nutrition?.entryCount + ' foods' : 'no recorded consumption'" [partial]="nutrition?.hasPartialNutritionData ?? false"></app-health-metric-card><app-health-metric-card label="Sessions" [valueText]="workouts?.dataAvailable ? workouts?.totalSessions + '' : ''" [meta]="workouts?.durationDataAvailable ? num(workouts?.totalDurationMinutes) + ' min' : 'duration not recorded'"></app-health-metric-card><app-health-metric-card label="Current weight" [valueText]="num(bodyProgress?.latestWeightKg)" unit=" kg" [meta]="bodyProgress?.lastWeightRecordDate || 'no measurement'"></app-health-metric-card><app-health-metric-card label="Active days" [valueText]="adherence?.dataAvailable ? adherence?.activeDays + '' : ''" [meta]="adherence?.activeDayRegularity !== null ? num(adherence?.activeDayRegularity) + ' %' : 'denominator unavailable'"></app-health-metric-card><app-health-metric-card label="Nutrition regularity" [valueText]="adherence?.nutritionDataAvailable ? num(adherence?.nutritionRegularity) : ''" unit=" %"></app-health-metric-card><app-health-metric-card label="Sport regularity" [valueText]="adherence?.sportDataAvailable ? num(adherence?.sportRegularity) : ''" unit=" %"></app-health-metric-card></section><nav class="overview-links"><a routerLink="/nutrition/tracking/journal">Food Tracking</a><a routerLink="/nutrition/tracking/goals">Goals</a><a routerLink="/workouts">Workout Tracking</a><a routerLink="/programs">Workout Programs</a><a routerLink="/progress">Progress</a><a routerLink="/nutrition/tracking/history">History</a></nav>`,
  styles: [`
    .overview { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 0.85rem; margin-bottom: 0.85rem; }
    .overview-links { display: flex; flex-wrap: wrap; gap: 0.5rem; margin: 0 0 0.25rem; }
    .overview-links a {
      display: inline-flex;
      align-items: center;
      gap: 0.4rem;
      padding: 0.4rem 0.8rem;
      border-radius: var(--radius-pill);
      border: 1px solid var(--border-color);
      background: rgba(148, 163, 184, 0.06);
      color: var(--text-secondary);
      font-size: var(--fs-xs);
      font-weight: 500;
      transition: all var(--duration-fast) var(--ease-out);
    }
    .overview-links a:hover { color: var(--primary); border-color: rgba(56, 189, 248, 0.35); background: var(--primary-soft); }
  `]
})
export class HealthOverviewComponent { @Input() nutrition?: HealthNutritionSummaryDto | null; @Input() workouts?: HealthWorkoutSummaryDto | null; @Input() bodyProgress?: HealthBodyProgressDto | null; @Input() goals?: HealthGoalsSummaryDto | null; @Input() adherence?: HealthAdherenceDto | null; num(value?: number | null): string { return value === null || value === undefined ? '' : `${Math.round(value * 100) / 100}`; } }
