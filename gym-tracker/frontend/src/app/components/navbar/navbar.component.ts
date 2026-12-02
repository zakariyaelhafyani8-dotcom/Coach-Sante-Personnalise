import { Component, ElementRef, HostListener, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from '../../services/auth.service';
import { NotificationService } from '../../services/notification.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  template: `
    <nav class="navbar" *ngIf="authService.isAuthenticated()">
      <div class="nav-container">
        <a routerLink="/dashboard" class="brand" (click)="closeAll()">
          <div class="brand-icon">
            <i class="fa-solid fa-heart-pulse"></i>
          </div>
          <div class="brand-text">
            <span class="brand-title">COACH<span class="highlight">SANTÉ</span></span>
            <span class="brand-sub">AI HEALTH PLATFORM</span>
          </div>
        </a>

        <div class="nav-links" [class.open]="mobileOpen()">
          <div class="mobile-section-label">Overview &amp; Coaching</div>
          <a routerLink="/dashboard" routerLinkActive="active" [routerLinkActiveOptions]="{exact: true}" class="nav-item" (click)="closeAll()">
            <i class="fa-solid fa-chart-pie"></i>
            <span>Health Dashboard</span>
          </a>
          <a routerLink="/workout-dashboard" routerLinkActive="active" class="nav-item" (click)="closeAll()">
            <i class="fa-solid fa-dumbbell"></i>
            <span>Workout Dashboard</span>
          </a>
          <a routerLink="/coach" routerLinkActive="active" class="nav-item nav-item-ai" (click)="closeAll()">
            <i class="fa-solid fa-robot"></i>
            <span>AI Coach</span>
          </a>
          <a routerLink="/programs" routerLinkActive="active" class="nav-item" (click)="closeAll()">
            <i class="fa-solid fa-diagram-project"></i>
            <span>Programs</span>
          </a>
          <a routerLink="/workouts" routerLinkActive="active" class="nav-item" (click)="closeAll()">
            <i class="fa-solid fa-calendar-check"></i>
            <span>Workouts</span>
          </a>
          <a routerLink="/exercises" routerLinkActive="active" class="nav-item" (click)="closeAll()">
            <i class="fa-solid fa-book-bookmark"></i>
            <span>Exercises</span>
          </a>
          <a routerLink="/nutrition" routerLinkActive="active" class="nav-item" (click)="closeAll()">
            <i class="fa-solid fa-utensils"></i>
            <span>Nutrition</span>
          </a>
          <a routerLink="/nutrition/tracking" routerLinkActive="active" class="nav-item" (click)="closeAll()">
            <i class="fa-solid fa-clipboard-list"></i>
            <span>Food Tracking</span>
          </a>
          <a routerLink="/lifestyle" routerLinkActive="active" class="nav-item" (click)="closeAll()">
            <i class="fa-solid fa-moon"></i>
            <span>Lifestyle</span>
          </a>

          <!-- Desktop grouped menu for secondary routes -->
          <div class="more-wrap desktop-more">
            <button type="button"
                    class="nav-item more-trigger"
                    [class.active]="isMoreRouteActive() || moreOpen()"
                    [attr.aria-expanded]="moreOpen()"
                    (click)="toggleMore($event)">
              <i class="fa-solid fa-grid-2 fa-shapes"></i>
              <span>More</span>
              <i class="fa-solid fa-chevron-down chevron" [class.rotated]="moreOpen()"></i>
            </button>
            <div class="more-menu" *ngIf="moreOpen()">
              <a routerLink="/workout-plans" routerLinkActive="active" class="dropdown-item" (click)="closeAll()">
                <i class="fa-solid fa-clipboard-list"></i>
                <span>Quick Plans</span>
              </a>
              <a routerLink="/progress" routerLinkActive="active" class="dropdown-item" (click)="closeAll()">
                <i class="fa-solid fa-weight-scale"></i>
                <span>Body Progress</span>
              </a>
              <a routerLink="/analytics" routerLinkActive="active" class="dropdown-item" (click)="closeAll()">
                <i class="fa-solid fa-chart-line"></i>
                <span>Analytics</span>
              </a>
              <a routerLink="/history" routerLinkActive="active" class="dropdown-item" (click)="closeAll()">
                <i class="fa-solid fa-clock-rotate-left"></i>
                <span>History</span>
              </a>
              <div class="dropdown-divider"></div>
              <a routerLink="/profile" routerLinkActive="active" class="dropdown-item" (click)="closeAll()">
                <i class="fa-solid fa-user-ninja"></i>
                <span>Profile</span>
              </a>
              <a routerLink="/settings" routerLinkActive="active" class="dropdown-item" (click)="closeAll()">
                <i class="fa-solid fa-gear"></i>
                <span>Settings</span>
              </a>
            </div>
          </div>

          <!-- Mobile flat items for secondary routes -->
          <div class="mobile-section-label">Tracking &amp; Account</div>
          <a routerLink="/workout-plans" routerLinkActive="active" class="nav-item mobile-only-link" (click)="closeAll()">
            <i class="fa-solid fa-clipboard-list"></i>
            <span>Quick Plans</span>
          </a>
          <a routerLink="/progress" routerLinkActive="active" class="nav-item mobile-only-link" (click)="closeAll()">
            <i class="fa-solid fa-weight-scale"></i>
            <span>Body Progress</span>
          </a>
          <a routerLink="/analytics" routerLinkActive="active" class="nav-item mobile-only-link" (click)="closeAll()">
            <i class="fa-solid fa-chart-line"></i>
            <span>Analytics</span>
          </a>
          <a routerLink="/history" routerLinkActive="active" class="nav-item mobile-only-link" (click)="closeAll()">
            <i class="fa-solid fa-clock-rotate-left"></i>
            <span>History</span>
          </a>
          <a routerLink="/profile" routerLinkActive="active" class="nav-item mobile-only-link" (click)="closeAll()">
            <i class="fa-solid fa-user-ninja"></i>
            <span>Profile</span>
          </a>
          <a routerLink="/settings" routerLinkActive="active" class="nav-item mobile-only-link" (click)="closeAll()">
            <i class="fa-solid fa-gear"></i>
            <span>Settings</span>
          </a>

          <div class="mobile-actions">
            <button class="btn btn-secondary btn-sm logout-btn" (click)="logout()" title="Logout">
              <i class="fa-solid fa-arrow-right-from-bracket"></i>
              <span>Logout</span>
            </button>
          </div>
        </div>

        <div class="nav-actions">
          <div class="notification-wrap">
            <button class="notification-btn" type="button" (click)="toggleNotifications($event)" title="Notifications" [attr.aria-expanded]="showNotifications()">
              <i class="fa-regular fa-bell"></i>
              <span class="notification-badge" *ngIf="notificationService.unreadCount() > 0">
                {{ notificationService.unreadCount() > 9 ? '9+' : notificationService.unreadCount() }}
              </span>
            </button>
            <div class="notification-panel" *ngIf="showNotifications()">
              <div class="panel-header">
                <strong>Notifications</strong>
                <span class="badge badge-LEGS">{{ notificationService.unreadCount() }} new</span>
              </div>
              <div class="panel-list">
                <button *ngFor="let item of notificationService.notifications()"
                        type="button"
                        class="notification-item"
                        [class.unread]="!item.isRead"
                        (click)="markRead(item.id)">
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.message }}</span>
                  <small>{{ formatDate(item.createdAt) }}</small>
                </button>
                <p *ngIf="notificationService.notifications().length === 0" class="panel-empty">No notifications yet.</p>
              </div>
            </div>
          </div>

          <div class="user-badge" routerLink="/profile" (click)="closeAll()">
            <div class="user-avatar">{{ getUserInitials() }}</div>
            <div class="user-info">
              <span class="user-name">{{ authService.currentUser()?.fullName || 'Athlete' }}</span>
              <span class="user-role">Member</span>
            </div>
          </div>

          <button class="btn btn-secondary btn-sm logout-btn desktop-only" type="button" (click)="logout()" title="Logout">
            <i class="fa-solid fa-arrow-right-from-bracket"></i>
            <span class="btn-text">Logout</span>
          </button>

          <button class="mobile-toggle" type="button" (click)="toggleMobile($event)" [attr.aria-expanded]="mobileOpen()" aria-label="Toggle navigation menu">
            <i class="fa-solid" [class.fa-bars]="!mobileOpen()" [class.fa-xmark]="mobileOpen()"></i>
          </button>
        </div>
      </div>
    </nav>
  `,
  styles: [`
    .navbar {
      background: rgba(9, 13, 22, 0.9);
      backdrop-filter: blur(16px);
      -webkit-backdrop-filter: blur(16px);
      border-bottom: 1px solid var(--border-color);
      position: sticky;
      top: 0;
      z-index: 200;
    }
    .nav-container {
      max-width: 1440px;
      margin: 0 auto;
      padding: 0.65rem 1.25rem;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      position: relative;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 0.65rem;
      text-decoration: none;
      flex-shrink: 0;
    }
    .brand-icon {
      width: 38px;
      height: 38px;
      border-radius: 11px;
      background: linear-gradient(135deg, var(--primary) 0%, var(--primary-hover) 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      font-size: 1.1rem;
      box-shadow: 0 4px 14px var(--primary-glow);
    }
    .brand-text { display: flex; flex-direction: column; }
    .brand-title {
      font-family: var(--font-heading);
      font-size: 1.15rem;
      font-weight: 800;
      letter-spacing: -0.02em;
      color: #fff;
      line-height: 1.05;
    }
    .brand-title .highlight { color: var(--primary); margin-left: 2px; }
    .brand-sub {
      font-size: 0.58rem;
      letter-spacing: 0.14em;
      color: var(--text-dim);
      font-weight: 700;
    }
    .nav-links {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 0.25rem;
      flex: 1;
      min-width: 0;
    }
    .nav-item {
      display: inline-flex;
      align-items: center;
      gap: 0.42rem;
      padding: 0.48rem 0.72rem;
      font-size: 0.84rem;
      white-space: nowrap;
      border-radius: var(--radius-md);
      color: var(--text-muted);
      font-weight: 600;
      text-decoration: none;
      background: transparent;
      border: 1px solid transparent;
      cursor: pointer;
      transition: all 0.2s ease;
      font-family: var(--font-body);
    }
    .nav-item:hover {
      color: #fff;
      background: rgba(255, 255, 255, 0.06);
    }
    .nav-item.active {
      color: var(--primary);
      background: rgba(16, 185, 129, 0.12);
      border-color: rgba(16, 185, 129, 0.28);
    }
    .nav-item-ai.active, .nav-item-ai:hover {
      color: #a5b4fc;
      background: rgba(99, 102, 241, 0.14);
      border-color: rgba(99, 102, 241, 0.3);
    }
    .more-wrap { position: relative; }
    .more-trigger .chevron {
      font-size: 0.65rem;
      transition: transform 0.2s ease;
    }
    .more-trigger .chevron.rotated { transform: rotate(180deg); }
    .more-menu {
      position: absolute;
      top: calc(100% + 10px);
      right: 0;
      min-width: 210px;
      padding: 0.45rem;
      background: var(--bg-card);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      box-shadow: var(--shadow-card);
      display: flex;
      flex-direction: column;
      gap: 0.2rem;
      z-index: 250;
    }
    .dropdown-item {
      display: flex;
      align-items: center;
      gap: 0.6rem;
      padding: 0.55rem 0.75rem;
      border-radius: var(--radius-sm);
      color: var(--text-muted);
      font-size: 0.85rem;
      font-weight: 600;
      text-decoration: none;
      transition: all 0.15s ease;
    }
    .dropdown-item:hover {
      color: #fff;
      background: rgba(255, 255, 255, 0.06);
    }
    .dropdown-item.active {
      color: var(--primary);
      background: rgba(16, 185, 129, 0.12);
    }
    .dropdown-divider {
      height: 1px;
      background: var(--border-color);
      margin: 0.25rem 0.4rem;
    }
    .nav-actions {
      display: flex;
      align-items: center;
      gap: 0.65rem;
      flex-shrink: 0;
    }
    .user-badge {
      display: flex;
      align-items: center;
      gap: 0.55rem;
      padding: 0.28rem 0.55rem;
      border-radius: var(--radius-md);
      background: rgba(255, 255, 255, 0.03);
      border: 1px solid var(--border-color);
      cursor: pointer;
      transition: background 0.2s ease;
    }
    .user-badge:hover { background: rgba(255, 255, 255, 0.08); }
    .user-avatar {
      width: 30px;
      height: 30px;
      border-radius: 50%;
      background: linear-gradient(135deg, #6366f1 0%, #a855f7 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      font-size: 0.75rem;
      font-weight: 700;
      flex-shrink: 0;
    }
    .user-info { display: flex; flex-direction: column; line-height: 1.1; }
    .user-name { font-size: 0.8rem; font-weight: 600; color: #fff; white-space: nowrap; }
    .user-role { font-size: 0.62rem; color: var(--text-dim); }
    .notification-wrap { position: relative; }
    .notification-btn {
      position: relative;
      width: 36px;
      height: 36px;
      border-radius: 50%;
      border: 1px solid var(--border-color);
      background: rgba(255, 255, 255, 0.04);
      color: var(--text-muted);
      font-size: 0.95rem;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.2s ease;
    }
    .notification-btn:hover { color: #fff; background: rgba(255, 255, 255, 0.09); }
    .notification-badge {
      position: absolute;
      top: -5px;
      right: -5px;
      min-width: 18px;
      height: 18px;
      padding: 0 4px;
      border-radius: 9999px;
      background: var(--danger);
      color: #fff;
      font-size: 0.64rem;
      font-weight: 800;
      display: flex;
      align-items: center;
      justify-content: center;
      border: 2px solid var(--bg-dark);
    }
    .notification-panel {
      position: absolute;
      top: calc(100% + 10px);
      right: 0;
      width: 340px;
      max-width: min(340px, calc(100vw - 1.5rem));
      background: var(--bg-card);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      box-shadow: 0 20px 45px rgba(0, 0, 0, 0.6);
      z-index: 250;
      overflow: hidden;
    }
    .panel-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 0.75rem 1rem;
      border-bottom: 1px solid var(--border-color);
      color: #fff;
      font-size: 0.9rem;
    }
    .panel-list { max-height: 360px; overflow-y: auto; }
    .notification-item {
      width: 100%;
      text-align: left;
      background: transparent;
      border: none;
      border-bottom: 1px solid var(--border-color);
      padding: 0.7rem 1rem;
      display: flex;
      flex-direction: column;
      gap: 0.15rem;
      cursor: pointer;
    }
    .notification-item:hover { background: rgba(255, 255, 255, 0.04); }
    .notification-item.unread { background: rgba(16, 185, 129, 0.07); }
    .notification-item strong { color: #fff; font-size: 0.82rem; }
    .notification-item span { color: var(--text-muted); font-size: 0.75rem; }
    .notification-item small { color: var(--text-dim); font-size: 0.65rem; }
    .panel-empty { padding: 1rem; color: var(--text-dim); font-size: 0.8rem; }
    .mobile-toggle, .mobile-actions, .mobile-only-link, .mobile-section-label { display: none; }

    @media (max-width: 1200px) {
      .user-info, .btn-text { display: none; }
      .nav-item { padding: 0.45rem 0.58rem; font-size: 0.8rem; }
    }

    @media (max-width: 1024px) {
      .mobile-toggle {
        display: inline-flex;
        width: 38px;
        height: 38px;
        border-radius: 10px;
        border: 1px solid var(--border-color);
        background: rgba(255, 255, 255, 0.04);
        color: #fff;
        font-size: 1.05rem;
        cursor: pointer;
        align-items: center;
        justify-content: center;
      }
      .desktop-only, .desktop-more { display: none; }
      .mobile-only-link { display: inline-flex; }
      .mobile-section-label {
        display: block;
        font-size: 0.68rem;
        font-weight: 700;
        text-transform: uppercase;
        letter-spacing: 0.08em;
        color: var(--text-dim);
        padding: 0.55rem 0.75rem 0.25rem;
      }
      .nav-links {
        display: none;
        position: absolute;
        top: calc(100% + 1px);
        left: 0;
        right: 0;
        flex-direction: column;
        align-items: stretch;
        gap: 0.2rem;
        padding: 0.65rem 1rem 1rem;
        background: rgba(9, 13, 22, 0.98);
        border-bottom: 1px solid var(--border-color);
        box-shadow: 0 20px 40px rgba(0, 0, 0, 0.55);
        max-height: calc(100vh - 68px);
        overflow-y: auto;
      }
      .nav-links.open { display: flex; }
      .nav-item {
        width: 100%;
        padding: 0.7rem 0.85rem;
        font-size: 0.9rem;
      }
      .mobile-actions {
        display: flex;
        padding-top: 0.65rem;
        margin-top: 0.35rem;
        border-top: 1px solid var(--border-color);
      }
      .mobile-actions .logout-btn { width: 100%; justify-content: center; }
    }

    @media (max-width: 480px) {
      .brand-sub { display: none; }
      .brand-title { font-size: 1.05rem; }
      .brand-icon { width: 34px; height: 34px; font-size: 0.95rem; }
      .user-badge { padding: 0.2rem; }
      .nav-container { padding: 0.55rem 0.75rem; gap: 0.5rem; }
      .notification-panel { right: -2.5rem; }
    }
  `]
})
export class NavbarComponent implements OnInit {
  authService = inject(AuthService);
  notificationService = inject(NotificationService);
  private router = inject(Router);
  private hostRef = inject(ElementRef<HTMLElement>);

  showNotifications = signal(false);
  mobileOpen = signal(false);
  moreOpen = signal(false);

  private readonly moreRoutes = ['/workout-plans', '/progress', '/analytics', '/history', '/profile', '/settings'];

  ngOnInit(): void {
    if (this.authService.isAuthenticated()) {
      this.notificationService.loadNotifications().subscribe({
        error: err => console.error('Failed to load notifications', err)
      });
    }

    this.router.events.pipe(filter(event => event instanceof NavigationEnd)).subscribe(() => {
      this.closeAll();
    });
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.hostRef.nativeElement.contains(event.target as Node)) {
      this.closeAll();
    }
  }

  isMoreRouteActive(): boolean {
    const current = this.router.url.split('?')[0];
    return this.moreRoutes.some(path => current.startsWith(path));
  }

  toggleMore(event: MouseEvent): void {
    event.stopPropagation();
    const next = !this.moreOpen();
    this.moreOpen.set(next);
    if (next) {
      this.showNotifications.set(false);
    }
  }

  toggleMobile(event: MouseEvent): void {
    event.stopPropagation();
    this.mobileOpen.update(v => !v);
    if (this.mobileOpen()) {
      this.showNotifications.set(false);
      this.moreOpen.set(false);
    }
  }

  closeAll(): void {
    this.mobileOpen.set(false);
    this.showNotifications.set(false);
    this.moreOpen.set(false);
  }

  toggleNotifications(event: MouseEvent): void {
    event.stopPropagation();
    const opening = !this.showNotifications();
    this.showNotifications.set(opening);
    if (opening) {
      this.mobileOpen.set(false);
      this.moreOpen.set(false);
      this.notificationService.loadNotifications().subscribe({
        error: err => console.error('Failed to load notifications', err)
      });
    }
  }

  markRead(id: number): void {
    const item = this.notificationService.notifications().find(notification => notification.id === id);
    if (item?.isRead) return;
    this.notificationService.markAsRead(id).subscribe({
      error: err => console.error('Failed to mark notification as read', err)
    });
  }

  logout(): void {
    this.closeAll();
    this.authService.logout();
  }

  formatDate(value?: string): string {
    if (!value) return '';
    const date = new Date(value);
    return isNaN(date.getTime()) ? '' : date.toLocaleDateString([], { month: 'short', day: 'numeric' });
  }

  getUserInitials(): string {
    const user = this.authService.currentUser();
    if (!user || !user.fullName) return 'U';
    return user.fullName
      .split(' ')
      .map(part => part[0])
      .join('')
      .toUpperCase()
      .substring(0, 2);
  }
}
