import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { LayoutService } from './layout.service';

interface NavItem {
  label: string;
  icon: string;
  route: string;
  exact?: boolean;
}

interface NavGroup {
  label: string;
  items: NavItem[];
}

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  template: `
    <aside
      class="sidebar"
      [class.collapsed]="layout.collapsed()"
      [class.mobile-open]="layout.mobileOpen()"
      aria-label="Navigation principale"
    >
      <div class="sidebar-brand">
        <a routerLink="/dashboard" class="brand" (click)="layout.closeMobile()" aria-label="Accueil CoachSanté">
          <span class="brand-mark"><i class="fa-solid fa-heart-pulse"></i></span>
          <span class="brand-copy">
            <span class="brand-title">Coach<span>Santé</span></span>
            <span class="brand-sub">HEALTH PLATFORM</span>
          </span>
        </a>
        <button
          type="button"
          class="collapse-btn"
          (click)="layout.toggleCollapsed()"
          [attr.aria-label]="layout.collapsed() ? 'Déployer le menu' : 'Réduire le menu'"
          [attr.aria-expanded]="!layout.collapsed()"
        >
          <i class="fa-solid" [class.fa-angles-left]="!layout.collapsed()" [class.fa-angles-right]="layout.collapsed()"></i>
        </button>
      </div>

      <nav class="sidebar-nav">
        <div class="nav-group" *ngFor="let group of groups">
          <p class="nav-group-label">{{ group.label }}</p>
          <a
            *ngFor="let item of group.items"
            class="nav-link"
            [routerLink]="item.route"
            routerLinkActive="active"
            [routerLinkActiveOptions]="{ exact: item.exact ?? false }"
            ariaCurrentWhenActive="page"
            [attr.title]="layout.collapsed() ? item.label : null"
            (click)="layout.closeMobile()"
          >
            <i class="nav-icon" [ngClass]="item.icon" aria-hidden="true"></i>
            <span class="nav-label">{{ item.label }}</span>
          </a>
        </div>
      </nav>

      <div class="sidebar-footer">
        <a routerLink="/profile" class="user-mini" (click)="layout.closeMobile()" [attr.title]="userName()">
          <span class="user-avatar">{{ initials() }}</span>
          <span class="user-copy">
            <strong>{{ userName() }}</strong>
            <small>Membre</small>
          </span>
        </a>
        <div class="footer-actions">
          <a routerLink="/settings" class="footer-icon" aria-label="Paramètres" title="Paramètres" (click)="layout.closeMobile()">
            <i class="fa-solid fa-gear" aria-hidden="true"></i>
          </a>
          <button type="button" class="footer-icon danger" aria-label="Se déconnecter" title="Se déconnecter" (click)="logout()">
            <i class="fa-solid fa-arrow-right-from-bracket" aria-hidden="true"></i>
          </button>
        </div>
      </div>
    </aside>

    <div class="sidebar-scrim" *ngIf="layout.mobileOpen()" (click)="layout.closeMobile()"></div>
  `,
  styles: [
    `
      :host { display: contents; }

      .sidebar {
        position: fixed;
        inset: 0 auto 0 0;
        width: var(--sidebar-width);
        display: flex;
        flex-direction: column;
        background: linear-gradient(180deg, #0d1728 0%, #0a1322 100%);
        border-right: 1px solid var(--border-color);
        z-index: 300;
        transition: width var(--duration-base) var(--ease-out), transform var(--duration-base) var(--ease-out);
      }

      .sidebar-brand {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 0.5rem;
        padding: 1.1rem 1rem;
        min-height: var(--topbar-height);
        border-bottom: 1px solid var(--border-color);
      }

      .brand {
        display: flex;
        align-items: center;
        gap: 0.65rem;
        min-width: 0;
        text-decoration: none;
      }

      .brand-mark {
        width: 40px;
        height: 40px;
        border-radius: 12px;
        display: grid;
        place-items: center;
        flex-shrink: 0;
        color: #04121d;
        font-size: 1.15rem;
        background: linear-gradient(140deg, #7dd3fc 0%, var(--primary) 45%, var(--secondary) 140%);
        box-shadow: 0 8px 22px -10px rgba(56, 189, 248, 0.8);
      }

      .brand-copy { display: flex; flex-direction: column; min-width: 0; line-height: 1.05; }
      .brand-title {
        font-family: var(--font-heading);
        font-size: 1.12rem;
        font-weight: 800;
        letter-spacing: -0.03em;
        color: var(--text-primary);
        white-space: nowrap;
      }
      .brand-title span { color: var(--primary); }
      .brand-sub {
        font-size: 0.55rem;
        letter-spacing: 0.18em;
        font-weight: 700;
        color: var(--text-muted);
        margin-top: 3px;
        white-space: nowrap;
      }

      .collapse-btn {
        width: 32px;
        height: 32px;
        flex-shrink: 0;
        border-radius: 9px;
        border: 1px solid var(--border-color);
        background: rgba(148, 163, 184, 0.06);
        color: var(--text-muted);
        cursor: pointer;
        transition: all var(--duration-fast) var(--ease-out);
      }
      .collapse-btn:hover { color: var(--primary); border-color: rgba(56, 189, 248, 0.4); }

      .sidebar-nav {
        flex: 1;
        overflow-y: auto;
        padding: 0.85rem 0.7rem 1rem;
        display: flex;
        flex-direction: column;
        gap: 0.9rem;
      }

      .nav-group { display: flex; flex-direction: column; gap: 0.18rem; }

      .nav-group-label {
        font-size: 0.62rem;
        font-weight: 700;
        text-transform: uppercase;
        letter-spacing: 0.14em;
        color: var(--text-muted);
        padding: 0.2rem 0.6rem 0.35rem;
      }

      .nav-link {
        position: relative;
        display: flex;
        align-items: center;
        gap: 0.7rem;
        padding: 0.56rem 0.65rem;
        border-radius: 10px;
        color: var(--text-secondary);
        font-size: 0.855rem;
        font-weight: 500;
        text-decoration: none;
        border: 1px solid transparent;
        transition: background var(--duration-fast) var(--ease-out),
          color var(--duration-fast) var(--ease-out),
          border-color var(--duration-fast) var(--ease-out);
      }

      .nav-link:hover {
        background: rgba(148, 163, 184, 0.08);
        color: var(--text-primary);
      }

      .nav-link.active {
        color: #e0f2fe;
        background: linear-gradient(90deg, rgba(56, 189, 248, 0.16), rgba(56, 189, 248, 0.04));
        border-color: rgba(56, 189, 248, 0.28);
      }

      .nav-link.active::before {
        content: '';
        position: absolute;
        left: -0.7rem;
        top: 20%;
        bottom: 20%;
        width: 3px;
        border-radius: 0 4px 4px 0;
        background: var(--primary);
        box-shadow: 0 0 12px var(--primary-glow);
      }

      .nav-icon {
        width: 20px;
        text-align: center;
        font-size: 0.92rem;
        flex-shrink: 0;
      }

      .nav-link.active .nav-icon { color: var(--primary); }

      .nav-label {
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .sidebar-footer {
        padding: 0.85rem 0.7rem;
        border-top: 1px solid var(--border-color);
        display: flex;
        align-items: center;
        gap: 0.5rem;
      }

      .user-mini {
        display: flex;
        align-items: center;
        gap: 0.6rem;
        min-width: 0;
        flex: 1;
        padding: 0.4rem;
        border-radius: 10px;
        text-decoration: none;
        transition: background var(--duration-fast) var(--ease-out);
      }
      .user-mini:hover { background: rgba(148, 163, 184, 0.08); }

      .user-avatar {
        width: 34px;
        height: 34px;
        flex-shrink: 0;
        border-radius: 50%;
        display: grid;
        place-items: center;
        font-size: 0.72rem;
        font-weight: 700;
        color: #fff;
        background: linear-gradient(135deg, var(--secondary), var(--primary));
      }

      .user-copy { display: flex; flex-direction: column; min-width: 0; line-height: 1.15; }
      .user-copy strong {
        font-size: 0.8rem;
        font-weight: 600;
        color: var(--text-primary);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }
      .user-copy small { font-size: 0.65rem; color: var(--text-muted); }

      .footer-actions { display: flex; gap: 0.25rem; }

      .footer-icon {
        width: 34px;
        height: 34px;
        border-radius: 9px;
        border: 1px solid transparent;
        background: transparent;
        color: var(--text-muted);
        cursor: pointer;
        display: grid;
        place-items: center;
        transition: all var(--duration-fast) var(--ease-out);
      }
      .footer-icon:hover { background: rgba(148, 163, 184, 0.1); color: var(--text-primary); }
      .footer-icon.danger:hover { background: var(--danger-soft); color: #fca5a5; }

      .sidebar-scrim { display: none; }

      /* Collapsed desktop state */
      .sidebar.collapsed { width: var(--sidebar-width-collapsed); }
      .sidebar.collapsed .brand-copy,
      .sidebar.collapsed .nav-group-label,
      .sidebar.collapsed .nav-label,
      .sidebar.collapsed .user-copy { display: none; }
      .sidebar.collapsed .sidebar-brand {
        flex-direction: column;
        justify-content: center;
        gap: 0.4rem;
        padding: 0.65rem 0.5rem;
      }
      .sidebar.collapsed .nav-link { justify-content: center; padding-inline: 0.5rem; }
      .sidebar.collapsed .nav-link.active::before { display: none; }
      .sidebar.collapsed .sidebar-footer { flex-direction: column; }
      .sidebar.collapsed .user-mini { justify-content: center; }

      @media (max-width: 1024px) {
        .sidebar {
          transform: translateX(-100%);
          width: min(300px, 86vw);
          box-shadow: var(--shadow-lg);
        }
        .sidebar.mobile-open { transform: translateX(0); }
        .sidebar.collapsed { width: min(300px, 86vw); }
        .sidebar.collapsed .brand-copy,
        .sidebar.collapsed .nav-group-label,
        .sidebar.collapsed .nav-label,
        .sidebar.collapsed .user-copy { display: flex; }
        .sidebar.collapsed .nav-group-label { display: block; }
        .sidebar.collapsed .collapse-btn { display: none; }
        .sidebar.collapsed .sidebar-brand { flex-direction: row; justify-content: space-between; padding-inline: 1rem; }
        .sidebar.collapsed .nav-link { justify-content: flex-start; padding-inline: 0.65rem; }
        .sidebar.collapsed .sidebar-footer { flex-direction: row; }
        .sidebar.collapsed .user-mini { justify-content: flex-start; }

        .sidebar-scrim {
          display: block;
          position: fixed;
          inset: 0;
          background: rgba(2, 6, 23, 0.62);
          backdrop-filter: blur(2px);
          z-index: 290;
          animation: fade-in var(--duration-base) var(--ease-out);
        }
      }
    `,
  ],
})
export class SidebarComponent {
  layout = inject(LayoutService);
  private authService = inject(AuthService);

  readonly groups: NavGroup[] = [
    {
      label: 'Pilotage',
      items: [
        { label: 'Health Dashboard', icon: 'fa-solid fa-chart-pie', route: '/dashboard', exact: true },
        { label: 'Workout Dashboard', icon: 'fa-solid fa-dumbbell', route: '/workout-dashboard' },
        { label: 'AI Coach', icon: 'fa-solid fa-robot', route: '/coach' },
      ],
    },
    {
      label: 'Entraînement',
      items: [
        { label: 'Programmes', icon: 'fa-solid fa-diagram-project', route: '/programs' },
        { label: 'Entraînements', icon: 'fa-solid fa-calendar-check', route: '/workouts' },
        { label: 'Exercices', icon: 'fa-solid fa-book-bookmark', route: '/exercises' },
        { label: 'Plans rapides', icon: 'fa-solid fa-list-check', route: '/workout-plans' },
      ],
    },
    {
      label: 'Nutrition',
      items: [
        { label: 'Nutrition', icon: 'fa-solid fa-utensils', route: '/nutrition', exact: true },
        { label: 'Suivi alimentaire', icon: 'fa-solid fa-clipboard-list', route: '/nutrition/tracking' },
        { label: 'Catalogue alimentaire', icon: 'fa-solid fa-basket-shopping', route: '/nutrition/foods' },
        { label: 'Objectifs nutritionnels', icon: 'fa-solid fa-bullseye', route: '/nutrition/tracking/goals' },
      ],
    },
    {
      label: 'Santé & suivi',
      items: [
        { label: 'Progression', icon: 'fa-solid fa-weight-scale', route: '/progress' },
        { label: 'Lifestyle', icon: 'fa-solid fa-moon', route: '/lifestyle' },
        { label: 'Analytics', icon: 'fa-solid fa-chart-line', route: '/analytics' },
        { label: 'Historique', icon: 'fa-solid fa-clock-rotate-left', route: '/history' },
      ],
    },
  ];

  userName(): string {
    return this.authService.currentUser()?.fullName || 'Athlète';
  }

  initials(): string {
    const name = this.userName();
    return name
      .split(' ')
      .filter(Boolean)
      .map(part => part[0])
      .join('')
      .toUpperCase()
      .slice(0, 2) || 'U';
  }

  logout(): void {
    this.layout.closeMobile();
    this.authService.logout();
  }
}
