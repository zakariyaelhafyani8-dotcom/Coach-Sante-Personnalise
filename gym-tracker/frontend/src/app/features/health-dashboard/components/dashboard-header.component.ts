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
      <div class="header-copy">
        <span class="eyebrow">Vue d'ensemble</span>
        <h1>Health Dashboard</h1>
        <p class="subtitle">
          Bonjour <strong>{{ userName || 'Athlète' }}</strong>, voici votre activité sur la période sélectionnée.
        </p>
        <span class="period-stamp"><i class="fa-regular fa-calendar" aria-hidden="true"></i> {{ today }} · {{ timezone }}</span>
      </div>

      <div class="period-controls" aria-label="Sélection de la période">
        <label class="period-field">
          <span>Période</span>
          <select class="form-control" [ngModel]="period" (ngModelChange)="changePeriod($event)">
            <option value="TODAY">Aujourd'hui</option>
            <option value="LAST_7_DAYS">7 derniers jours</option>
            <option value="LAST_30_DAYS">30 derniers jours</option>
            <option value="LAST_90_DAYS">90 derniers jours</option>
            <option value="CUSTOM">Période personnalisée</option>
          </select>
        </label>
        <label class="period-field" *ngIf="period === 'CUSTOM'">
          <span>Du</span>
          <input class="form-control" type="date" [ngModel]="from" (ngModelChange)="changeFrom($event)" />
        </label>
        <label class="period-field" *ngIf="period === 'CUSTOM'">
          <span>Au</span>
          <input class="form-control" type="date" [ngModel]="to" (ngModelChange)="changeTo($event)" />
        </label>
        <button type="button" class="btn btn-secondary" (click)="refresh.emit()">
          <i class="fa-solid fa-rotate" aria-hidden="true"></i>
          <span>Actualiser</span>
        </button>
      </div>
    </header>
  `,
  styles: [`
    .dashboard-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-end;
      gap: 1.25rem;
      flex-wrap: wrap;
      margin-bottom: 1.75rem;
      padding: 1.5rem;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-xl);
      background:
        radial-gradient(520px 240px at 100% 0%, rgba(56, 189, 248, 0.12), transparent 65%),
        linear-gradient(180deg, rgba(255, 255, 255, 0.02), transparent),
        var(--surface);
      box-shadow: var(--shadow-card);
    }
    .header-copy h1 { margin: 0.25rem 0 0.35rem; font-size: var(--fs-h1); letter-spacing: -0.03em; }
    .subtitle { color: var(--text-secondary); font-size: var(--fs-sm); }
    .subtitle strong { color: var(--text-primary); }
    .period-stamp {
      display: inline-flex;
      align-items: center;
      gap: 0.4rem;
      margin-top: 0.7rem;
      font-size: var(--fs-xs);
      color: var(--text-muted);
      background: rgba(148, 163, 184, 0.08);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-pill);
      padding: 0.28rem 0.7rem;
    }
    .period-controls { display: flex; gap: 0.65rem; align-items: flex-end; flex-wrap: wrap; }
    .period-field { display: flex; flex-direction: column; gap: 0.35rem; font-size: var(--fs-xs); color: var(--text-muted); }
    .period-field .form-control { min-width: 150px; }
    @media (max-width: 768px) {
      .dashboard-header { flex-direction: column; align-items: stretch; padding: 1.25rem; }
      .period-controls { width: 100%; }
      .period-field { flex: 1; }
      .period-field .form-control { min-width: 0; width: 100%; }
      .period-controls .btn { width: 100%; }
    }
  `]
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
