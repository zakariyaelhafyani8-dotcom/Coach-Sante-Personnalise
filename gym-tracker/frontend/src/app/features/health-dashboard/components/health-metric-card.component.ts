import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-health-metric-card',
  standalone: true,
  imports: [CommonModule],
  template: `
    <article class="metric-card" [class.partial]="partial" [attr.aria-label]="label + ': ' + (valueText || 'indisponible')">
      <div class="metric-top">
        <span class="metric-label">{{ label }}</span>
        <span class="metric-dot" [class.warn]="partial"></span>
      </div>
      <strong class="metric-value">{{ valueText || '—' }}<span *ngIf="unit && valueText">{{ unit }}</span></strong>
      <div class="metric-meta" *ngIf="meta">{{ meta }}</div>
      <span class="metric-state" *ngIf="!valueText">Donnée indisponible</span>
      <span class="metric-state partial-state" *ngIf="partial">Données partielles</span>
    </article>
  `,
  styles: [`
    .metric-card {
      min-width: 0;
      position: relative;
      overflow: hidden;
      padding: 1rem 1.05rem;
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      background:
        linear-gradient(180deg, rgba(255, 255, 255, 0.02), transparent),
        var(--surface);
      transition: border-color var(--duration-base) var(--ease-out), transform var(--duration-base) var(--ease-out);
    }
    .metric-card::after {
      content: '';
      position: absolute;
      inset: 0 auto 0 0;
      width: 2px;
      background: linear-gradient(180deg, var(--primary), transparent);
      opacity: 0.5;
    }
    .metric-card:hover { border-color: rgba(56, 189, 248, 0.3); transform: translateY(-1px); }
    .metric-card.partial { border-color: rgba(245, 158, 11, 0.35); }
    .metric-card.partial::after { background: linear-gradient(180deg, var(--warning), transparent); }
    .metric-top { display: flex; align-items: center; justify-content: space-between; gap: 0.5rem; }
    .metric-label { color: var(--text-secondary); font-size: var(--fs-2xs); font-weight: 700; text-transform: uppercase; letter-spacing: 0.06em; }
    .metric-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--success); opacity: 0.7; flex-shrink: 0; }
    .metric-dot.warn { background: var(--warning); }
    .metric-value {
      display: block;
      margin: 0.45rem 0 0.2rem;
      font-family: var(--font-heading);
      font-size: 1.45rem;
      font-weight: 700;
      letter-spacing: -0.02em;
      color: var(--text-primary);
      overflow-wrap: anywhere;
      font-variant-numeric: tabular-nums;
    }
    .metric-value span { color: var(--text-secondary); font-size: 0.78rem; margin-left: 0.18rem; font-weight: 500; }
    .metric-meta, .metric-state { color: var(--text-muted); font-size: var(--fs-2xs); }
    .metric-state { display: inline-block; margin-top: 0.3rem; }
    .partial-state { color: var(--warning); }
  `]
})
export class HealthMetricCardComponent {
  @Input() label = '';
  @Input() valueText = '';
  @Input() unit = '';
  @Input() meta = '';
  @Input() partial = false;
}
