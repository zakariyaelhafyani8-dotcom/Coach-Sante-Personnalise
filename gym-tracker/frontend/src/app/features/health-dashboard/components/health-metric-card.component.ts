import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-health-metric-card',
  standalone: true,
  imports: [CommonModule],
  template: `
    <article class="metric-card" [class.partial]="partial" [attr.aria-label]="label + ': ' + (valueText || 'unavailable')">
      <div class="metric-label">{{ label }}</div>
      <strong class="metric-value">{{ valueText || '—' }}<span *ngIf="unit && valueText">{{ unit }}</span></strong>
      <div class="metric-meta" *ngIf="meta">{{ meta }}</div>
      <span class="metric-state" *ngIf="!valueText">Data unavailable</span><span class="metric-state partial" *ngIf="partial">Partial data</span>
    </article>
  `,
  styles: [`.metric-card { min-width:0; padding:1rem; border:1px solid var(--border-color); border-radius:var(--radius-md); background:var(--bg-card); }.metric-label { color:var(--text-muted); font-size:.75rem; font-weight:700; text-transform:uppercase; }.metric-value { display:block; margin:.4rem 0; font-size:1.5rem; overflow-wrap:anywhere; }.metric-value span { color:var(--text-muted); font-size:.8rem; margin-left:.25rem; }.metric-meta,.metric-state { color:var(--text-muted); font-size:.75rem; }.partial { border-color:var(--accent-amber); }`]
})
export class HealthMetricCardComponent {
  @Input() label = '';
  @Input() valueText = '';
  @Input() unit = '';
  @Input() meta = '';
  @Input() partial = false;
}
