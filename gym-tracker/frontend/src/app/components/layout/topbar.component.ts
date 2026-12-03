import { CommonModule } from '@angular/common';
import { Component, ElementRef, HostListener, OnInit, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from '../../services/auth.service';
import { NotificationService } from '../../services/notification.service';
import { LayoutService } from './layout.service';

interface PageMeta {
  title: string;
  section: string;
}

const PAGES: { match: string; meta: PageMeta }[] = [
  { match: '/dashboard', meta: { title: 'Health Dashboard', section: 'Pilotage' } },
  { match: '/workout-dashboard', meta: { title: 'Workout Dashboard', section: 'Pilotage' } },
  { match: '/coach', meta: { title: 'AI Coach', section: 'Pilotage' } },
  { match: '/programs', meta: { title: 'Programmes', section: 'Entraînement' } },
  { match: '/workouts', meta: { title: 'Entraînements', section: 'Entraînement' } },
  { match: '/exercises', meta: { title: 'Exercices', section: 'Entraînement' } },
  { match: '/workout-plans', meta: { title: 'Plans rapides', section: 'Entraînement' } },
  { match: '/nutrition/tracking/journal', meta: { title: 'Journal alimentaire', section: 'Nutrition' } },
  { match: '/nutrition/tracking/history', meta: { title: 'Historique nutrition', section: 'Nutrition' } },
  { match: '/nutrition/tracking/goals', meta: { title: 'Objectifs nutritionnels', section: 'Nutrition' } },
  { match: '/nutrition/tracking/meals', meta: { title: 'Détail du repas', section: 'Nutrition' } },
  { match: '/nutrition/tracking', meta: { title: 'Suivi alimentaire', section: 'Nutrition' } },
  { match: '/nutrition/foods', meta: { title: 'Catalogue alimentaire', section: 'Nutrition' } },
  { match: '/nutrition', meta: { title: 'Nutrition', section: 'Nutrition' } },
  { match: '/progress', meta: { title: 'Progression corporelle', section: 'Santé & suivi' } },
  { match: '/lifestyle', meta: { title: 'Lifestyle & récupération', section: 'Santé & suivi' } },
  { match: '/analytics', meta: { title: 'Analytics', section: 'Santé & suivi' } },
  { match: '/history', meta: { title: 'Historique', section: 'Santé & suivi' } },
  { match: '/profile', meta: { title: 'Profil', section: 'Compte' } },
  { match: '/settings', meta: { title: 'Paramètres', section: 'Compte' } },
];

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <header class="topbar">
      <button
        type="button"
        class="icon-btn menu-btn"
        (click)="layout.toggleMobile()"
        [attr.aria-expanded]="layout.mobileOpen()"
        aria-label="Ouvrir la navigation"
      >
        <i class="fa-solid fa-bars" aria-hidden="true"></i>
      </button>

      <div class="page-identity">
        <nav class="breadcrumb" aria-label="Fil d'Ariane">
          <span>CoachSanté</span>
          <i class="fa-solid fa-chevron-right" aria-hidden="true"></i>
          <span>{{ page().section }}</span>
        </nav>
        <h1 class="topbar-title">{{ page().title }}</h1>
      </div>

      <div class="topbar-actions">
        <a routerLink="/workouts" class="btn btn-primary btn-sm quick-action">
          <i class="fa-solid fa-plus" aria-hidden="true"></i>
          <span>Nouvelle séance</span>
        </a>

        <div class="popover-anchor">
          <button
            type="button"
            class="icon-btn"
            (click)="toggleNotifications($event)"
            [attr.aria-expanded]="showNotifications()"
            [attr.aria-label]="'Notifications, ' + notificationService.unreadCount() + ' non lues'"
            title="Notifications"
          >
            <i class="fa-regular fa-bell" aria-hidden="true"></i>
            <span class="notif-badge" *ngIf="notificationService.unreadCount() > 0">
              {{ notificationService.unreadCount() > 9 ? '9+' : notificationService.unreadCount() }}
            </span>
          </button>

          <div class="popover panel-notifications" *ngIf="showNotifications()">
            <div class="popover-head">
              <strong>Notifications</strong>
              <span class="badge badge-primary">{{ notificationService.unreadCount() }} nouvelles</span>
            </div>
            <div class="popover-scroll">
              <button
                type="button"
                *ngFor="let item of notificationService.notifications()"
                class="notif-item"
                [class.unread]="!item.isRead"
                (click)="markRead(item.id)"
              >
                <strong>{{ item.title }}</strong>
                <span>{{ item.message }}</span>
                <small>{{ formatDate(item.createdAt) }}</small>
              </button>
              <p *ngIf="notificationService.notifications().length === 0" class="popover-empty">Aucune notification.</p>
            </div>
          </div>
        </div>

        <div class="popover-anchor">
          <button
            type="button"
            class="user-trigger"
            (click)="toggleUserMenu($event)"
            [attr.aria-expanded]="showUserMenu()"
            aria-label="Menu du compte"
          >
            <span class="user-avatar">{{ initials() }}</span>
            <span class="user-name">{{ userName() }}</span>
            <i class="fa-solid fa-chevron-down chevron" [class.rotated]="showUserMenu()" aria-hidden="true"></i>
          </button>

          <div class="popover panel-user" *ngIf="showUserMenu()">
            <div class="user-card">
              <span class="user-avatar large">{{ initials() }}</span>
              <div>
                <strong>{{ userName() }}</strong>
                <small>{{ authService.currentUser()?.email }}</small>
              </div>
            </div>
            <a routerLink="/profile" class="menu-link" (click)="closeAll()">
              <i class="fa-solid fa-user" aria-hidden="true"></i> Mon profil
            </a>
            <a routerLink="/settings" class="menu-link" (click)="closeAll()">
              <i class="fa-solid fa-gear" aria-hidden="true"></i> Paramètres
            </a>
            <button type="button" class="menu-link danger" (click)="logout()">
              <i class="fa-solid fa-arrow-right-from-bracket" aria-hidden="true"></i> Se déconnecter
            </button>
          </div>
        </div>
      </div>
    </header>
  `,
  styles: [
    `
      :host { display: block; }

      .topbar {
        position: sticky;
        top: 0;
        z-index: 200;
        display: flex;
        align-items: center;
        gap: 1rem;
        min-height: var(--topbar-height);
        padding: 0.6rem clamp(16px, 2.2vw, 32px);
        background: rgba(11, 18, 32, 0.82);
        backdrop-filter: blur(16px);
        -webkit-backdrop-filter: blur(16px);
        border-bottom: 1px solid var(--border-color);
      }

      .page-identity { min-width: 0; flex: 1; }

      .breadcrumb {
        display: flex;
        align-items: center;
        gap: 0.4rem;
        font-size: 0.68rem;
        color: var(--text-muted);
        font-weight: 500;
      }
      .breadcrumb i { font-size: 0.5rem; opacity: 0.7; }
      .breadcrumb span:last-child { color: var(--text-secondary); }

      .topbar-title {
        font-size: 1.05rem;
        font-weight: 650;
        letter-spacing: -0.02em;
        color: var(--text-primary);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .topbar-actions {
        display: flex;
        align-items: center;
        gap: 0.55rem;
        flex-shrink: 0;
      }

      .icon-btn {
        position: relative;
        width: 40px;
        height: 40px;
        border-radius: var(--radius-md);
        border: 1px solid var(--border-color);
        background: rgba(148, 163, 184, 0.05);
        color: var(--text-secondary);
        cursor: pointer;
        display: grid;
        place-items: center;
        font-size: 0.95rem;
        transition: all var(--duration-fast) var(--ease-out);
      }
      .icon-btn:hover { color: var(--text-primary); background: rgba(148, 163, 184, 0.12); }

      .menu-btn { display: none; }

      .notif-badge {
        position: absolute;
        top: -5px;
        right: -5px;
        min-width: 18px;
        height: 18px;
        padding: 0 4px;
        border-radius: var(--radius-pill);
        background: var(--danger);
        color: #fff;
        font-size: 0.62rem;
        font-weight: 700;
        display: grid;
        place-items: center;
        border: 2px solid var(--background);
      }

      .popover-anchor { position: relative; }

      .user-trigger {
        display: flex;
        align-items: center;
        gap: 0.55rem;
        padding: 0.25rem 0.5rem 0.25rem 0.25rem;
        border-radius: var(--radius-md);
        border: 1px solid var(--border-color);
        background: rgba(148, 163, 184, 0.05);
        color: var(--text-primary);
        cursor: pointer;
        transition: background var(--duration-fast) var(--ease-out);
      }
      .user-trigger:hover { background: rgba(148, 163, 184, 0.12); }

      .user-avatar {
        width: 32px;
        height: 32px;
        flex-shrink: 0;
        border-radius: 50%;
        display: grid;
        place-items: center;
        font-size: 0.68rem;
        font-weight: 700;
        color: #fff;
        background: linear-gradient(135deg, var(--secondary), var(--primary));
      }
      .user-avatar.large { width: 42px; height: 42px; font-size: 0.8rem; }

      .user-name {
        font-size: 0.8rem;
        font-weight: 600;
        max-width: 130px;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
      }

      .chevron { font-size: 0.6rem; color: var(--text-muted); transition: transform var(--duration-fast) var(--ease-out); }
      .chevron.rotated { transform: rotate(180deg); }

      .popover {
        position: absolute;
        top: calc(100% + 10px);
        right: 0;
        background: var(--surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-lg);
        box-shadow: var(--shadow-lg);
        z-index: 260;
        overflow: hidden;
        animation: fade-up var(--duration-fast) var(--ease-out);
      }

      .panel-notifications { width: 340px; max-width: min(340px, calc(100vw - 24px)); }

      .popover-head {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 0.75rem 0.95rem;
        border-bottom: 1px solid var(--border-color);
        font-size: 0.85rem;
      }
      .popover-scroll { max-height: 360px; overflow-y: auto; }

      .notif-item {
        width: 100%;
        text-align: left;
        display: flex;
        flex-direction: column;
        gap: 0.12rem;
        padding: 0.7rem 0.95rem;
        border: none;
        border-bottom: 1px solid var(--border-color);
        background: transparent;
        cursor: pointer;
      }
      .notif-item:hover { background: rgba(148, 163, 184, 0.06); }
      .notif-item.unread { background: rgba(56, 189, 248, 0.06); }
      .notif-item strong { font-size: 0.8rem; color: var(--text-primary); }
      .notif-item span { font-size: 0.75rem; color: var(--text-secondary); }
      .notif-item small { font-size: 0.65rem; color: var(--text-muted); }

      .popover-empty { padding: 1rem; font-size: 0.8rem; color: var(--text-muted); }

      .panel-user { width: 240px; padding: 0.4rem; }

      .user-card {
        display: flex;
        align-items: center;
        gap: 0.6rem;
        padding: 0.6rem;
        border-bottom: 1px solid var(--border-color);
        margin-bottom: 0.3rem;
      }
      .user-card strong { display: block; font-size: 0.82rem; }
      .user-card small { font-size: 0.68rem; color: var(--text-muted); word-break: break-all; }

      .menu-link {
        display: flex;
        align-items: center;
        gap: 0.6rem;
        width: 100%;
        padding: 0.55rem 0.65rem;
        border: none;
        background: transparent;
        border-radius: var(--radius-sm);
        color: var(--text-secondary);
        font-size: 0.82rem;
        text-decoration: none;
        cursor: pointer;
        text-align: left;
      }
      .menu-link:hover { background: rgba(148, 163, 184, 0.1); color: var(--text-primary); }
      .menu-link.danger { color: #fca5a5; }
      .menu-link.danger:hover { background: var(--danger-soft); }
      .menu-link i { width: 16px; text-align: center; }

      @media (max-width: 1024px) {
        .menu-btn { display: grid; }
        .quick-action { display: none; }
      }

      @media (max-width: 640px) {
        .user-name, .chevron { display: none; }
        .user-trigger { padding: 0.2rem; border: none; background: transparent; }
        .breadcrumb { display: none; }
        .topbar-title { font-size: 0.98rem; }
      }
    `,
  ],
})
export class TopbarComponent implements OnInit {
  layout = inject(LayoutService);
  authService = inject(AuthService);
  notificationService = inject(NotificationService);
  private router = inject(Router);
  private hostRef = inject(ElementRef<HTMLElement>);

  showNotifications = signal(false);
  showUserMenu = signal(false);
  page = signal<PageMeta>({ title: 'CoachSanté', section: 'Application' });

  ngOnInit(): void {
    this.updatePage();

    if (this.authService.isAuthenticated()) {
      this.notificationService.loadNotifications().subscribe({ error: () => undefined });
    }

    this.router.events
      .pipe(filter(event => event instanceof NavigationEnd))
      .subscribe(() => {
        this.updatePage();
        this.closeAll();
      });
  }

  private updatePage(): void {
    const url = this.router.url.split('?')[0];
    this.page.set(PAGES.find(entry => url.startsWith(entry.match))?.meta ?? { title: 'CoachSanté', section: 'Application' });
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.hostRef.nativeElement.contains(event.target as Node)) {
      this.closeAll();
    }
  }

  toggleNotifications(event: MouseEvent): void {
    event.stopPropagation();
    const opening = !this.showNotifications();
    this.showNotifications.set(opening);
    this.showUserMenu.set(false);
    if (opening) {
      this.notificationService.loadNotifications().subscribe({ error: () => undefined });
    }
  }

  toggleUserMenu(event: MouseEvent): void {
    event.stopPropagation();
    this.showUserMenu.update(value => !value);
    this.showNotifications.set(false);
  }

  markRead(id: number): void {
    const item = this.notificationService.notifications().find(notification => notification.id === id);
    if (item?.isRead) return;
    this.notificationService.markAsRead(id).subscribe({ error: () => undefined });
  }

  closeAll(): void {
    this.showNotifications.set(false);
    this.showUserMenu.set(false);
  }

  logout(): void {
    this.closeAll();
    this.authService.logout();
  }

  userName(): string {
    return this.authService.currentUser()?.fullName || 'Athlète';
  }

  initials(): string {
    return this.userName()
      .split(' ')
      .filter(Boolean)
      .map(part => part[0])
      .join('')
      .toUpperCase()
      .slice(0, 2) || 'U';
  }

  formatDate(value?: string): string {
    if (!value) return '';
    const date = new Date(value);
    return isNaN(date.getTime()) ? '' : date.toLocaleDateString('fr-FR', { month: 'short', day: 'numeric' });
  }
}
