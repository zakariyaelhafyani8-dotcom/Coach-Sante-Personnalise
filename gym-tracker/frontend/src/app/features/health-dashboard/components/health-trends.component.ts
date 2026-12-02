import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HealthTrendDto, HealthTrendMetric } from '../models/health-dashboard.models';
import { HealthTrendChartComponent } from './health-trend-chart.component';
import { DashboardEmptyStateComponent } from './dashboard-empty-state.component';

@Component({ selector: 'app-health-trends', standalone: true, imports: [CommonModule, FormsModule, HealthTrendChartComponent, DashboardEmptyStateComponent], template: `<section class="card" aria-label="Trends"><header class="section-header"><div><h2>Trends</h2><p>Chronological points; gaps remain empty.</p></div><label>Metric<select [ngModel]="selected" (ngModelChange)="selected=$event; metricChange.emit($event)"><option *ngFor="let m of metrics" [value]="m">{{ label(m) }}</option></select></label></header><ng-container *ngIf="trend?.dataAvailable; else empty"><app-health-trend-chart [trend]="trend"></app-health-trend-chart><p *ngIf="trend?.hasPartialNutritionData" class="warning">Partial data.</p><p class="summary">First {{ num(trend?.firstValue) }} · last {{ num(trend?.lastValue) }} · change {{ num(trend?.change) }} {{ trend?.unit }} <span *ngIf="trend?.trend">{{ trendLabel(trend?.trend) }}</span></p></ng-container><ng-template #empty><app-dashboard-empty-state title="Trend unavailable" message="Not enough data for a reliable chart."></app-dashboard-empty-state></ng-template></section>`, styles: [`.section-header { display:flex; justify-content:space-between; gap:.5rem; }.warning { color:var(--accent-amber); }.summary { color:var(--text-muted); }`] })
export class HealthTrendsComponent {
  @Input() trend?: HealthTrendDto | null;
  @Input() metrics: HealthTrendMetric[] = ['CALORIES','PROTEIN','CARBOHYDRATES','FAT','FIBER','WORKOUTS','DURATION','WEIGHT','BODY_FAT_PCT','WAIST_CM','CHEST_CM','ARM_CM'];
  @Input() selected: HealthTrendMetric = 'CALORIES';
  @Output() metricChange = new EventEmitter<HealthTrendMetric>();
  label(m: string): string { return ({CALORIES:'Calories',PROTEIN:'Protein',CARBOHYDRATES:'Carbohydrates',FAT:'Fat',FIBER:'Fiber',WORKOUTS:'Sessions',DURATION:'Duration',WEIGHT:'Weight',BODY_FAT_PCT:'Body fat',WAIST_CM:'Waist',CHEST_CM:'Chest',ARM_CM:'Arm'})[m] ?? m; }
  trendLabel(trend?: string | null): string { return trend === 'UP' ? 'Up' : trend === 'DOWN' ? 'Down' : trend === 'STABLE' ? 'Stable' : ''; }
  num(v?: number | null): string { return v === null || v === undefined ? '—' : `${Math.round(v * 100) / 100}`; }
}
