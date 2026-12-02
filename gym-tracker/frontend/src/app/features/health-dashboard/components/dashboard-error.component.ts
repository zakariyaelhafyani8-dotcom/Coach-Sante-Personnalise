import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({ selector: 'app-dashboard-error', standalone: true, template: `<div class="error" role="alert"><strong>{{ title }}</strong><p>{{ message }}</p><button type="button" class="btn btn-secondary btn-sm" (click)="retry.emit()">Retry</button></div>`, styles: [`.error { padding:1rem; border:1px solid var(--danger); border-radius:var(--radius-md); color:#fca5a5; }.error p { margin:.35rem 0 .6rem; }`] })
export class DashboardErrorComponent { @Input() title = 'Section unavailable'; @Input() message = 'Unable to load this data.'; @Output() retry = new EventEmitter<void>(); }
