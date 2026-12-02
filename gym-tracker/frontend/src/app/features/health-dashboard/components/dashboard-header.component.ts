import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HealthPeriod, HealthPeriodType } from '../models/health-dashboard.models';

@Component({
  selector: 'app-dashboard-header',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <header class="dashboard-header">
      <div><p class="eyebrow">Overview</p><h1>Health Dashboard</h1><p class="subtitle">Welcome {{ userName || 'Athlete' }}, here is your activity for this period.</p><time>{{ today }} · {{ timezone }}</time></div>
      <div class="period-controls" aria-label="Period selection">
        <label>Period<select [ngModel]="period" (ngModelChange)="changePeriod($event)"><option value="TODAY">Today</option><option value="LAST_7_DAYS">Last 7 days</option><option value="LAST_30_DAYS">Last 30 days</option><option value="LAST_90_DAYS">Last 90 days</option><option value="CUSTOM">Custom period</option></select></label>
        <label *ngIf="period === 'CUSTOM'">From<input type="date" [ngModel]="from" (ngModelChange)="changeFrom($event)" /></label><label *ngIf="period === 'CUSTOM'">To<input type="date" [ngModel]="to" (ngModelChange)="changeTo($event)" /></label>
        <button type="button" class="btn btn-secondary" (click)="refresh.emit()">Refresh</button>
      </div>
    </header>
  `,
  styles: [`.dashboard-header { display:flex; justify-content:space-between; gap:1rem; flex-wrap:wrap; margin-bottom:1.5rem; }.eyebrow { color:var(--primary); text-transform:uppercase; letter-spacing:.08em; font-size:.72rem; font-weight:700; margin:0; }.subtitle { color:var(--text-muted); margin:.35rem 0; }time { color:var(--text-muted); font-size:.78rem; }.period-controls { display:flex; gap:.65rem; align-items:end; flex-wrap:wrap; }label { display:flex; flex-direction:column; gap:.25rem; font-size:.78rem; color:var(--text-muted); }@media(max-width:768px){ .dashboard-header { flex-direction:column; }.period-controls { width:100%; } }`]
})
export class DashboardHeaderComponent {
  @Input() userName = '';
  @Input() period: HealthPeriodType = 'LAST_30_DAYS';
  @Input() from = '';
  @Input() to = '';
  @Input() timezone = 'UTC';
  @Input() today = '';
  @Output() periodChange = new EventEmitter<HealthPeriod>();
  @Output() refresh = new EventEmitter<void>();

  changePeriod(period: HealthPeriodType): void { this.period = period; this.emit(); }
  changeFrom(from: string): void { this.from = from; this.emit(); }
  changeTo(to: string): void { this.to = to; this.emit(); }
  private emit(): void { this.periodChange.emit({ period: this.period, from: this.from || undefined, to: this.to || undefined, timezone: this.timezone }); }
}
