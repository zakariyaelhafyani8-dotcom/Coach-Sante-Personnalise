import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';

@Component({ selector: 'app-dashboard-empty-state', standalone: true, imports: [CommonModule], template: `<div class="empty" role="status"><strong>{{ title }}</strong><p>{{ message }}</p></div>`, styles: [`.empty { padding:1rem; border:1px dashed var(--border-color); border-radius:var(--radius-md); color:var(--text-muted); }.empty p { margin:.35rem 0 0; }`] })
export class DashboardEmptyStateComponent { @Input() title = 'No data'; @Input() message = 'No data recorded for this period.'; }
