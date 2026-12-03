import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class LayoutService {
  private readonly COLLAPSE_KEY = 'coach_sante_sidebar_collapsed';

  mobileOpen = signal(false);
  collapsed = signal(localStorage.getItem(this.COLLAPSE_KEY) === 'true');

  toggleMobile(): void {
    this.mobileOpen.update(value => !value);
  }

  closeMobile(): void {
    this.mobileOpen.set(false);
  }

  toggleCollapsed(): void {
    const next = !this.collapsed();
    this.collapsed.set(next);
    localStorage.setItem(this.COLLAPSE_KEY, String(next));
  }
}
