import { Component } from '@angular/core';

@Component({ selector: 'app-dashboard-loading', standalone: true, template: `<div class="loading" role="status" aria-live="polite"><span class="skeleton"></span><span class="skeleton short"></span><p>Loading…</p></div>`, styles: [`.loading { display:flex; flex-direction:column; gap:.5rem; padding:1rem; }.skeleton { height:1rem; border-radius:6px; background:rgba(255,255,255,.08); }.skeleton.short { width:45%; }`] })
export class DashboardLoadingComponent {}
