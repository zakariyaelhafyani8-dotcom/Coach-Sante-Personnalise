import { Component, OnInit, inject, signal } from '@angular/core';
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
        <a routerLink="/dashboard" class="brand" (click)="closeMobile()">
          <div class="brand-icon">
            <i class="fa-solid fa-dumbbell"></i>
          </div>
          <div class="brand-text">
            <span class="brand-title">IRON<span class="highlight">PULSE</span></span>
            <span class="brand-sub">GROWTH TRACKER</span>
          </div>
        </a>

        <button class="mobile-toggle" type="button" (click)="toggleMobile()" [attr.aria-expanded]="mobileOpen()" aria-label="Toggle navigation menu">
          <i class="fa-solid" [class.fa-bars]="!mobileOpen()" [class.fa-xmark]="mobileOpen()"></i>
        </button>

        <div class="nav-links" [class.open]="mobileOpen()">
          <a routerLink="/dashboard" routerLinkActive="active" [routerLinkActiveOptions]="{exact: true}" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-chart-pie"></i>
            <span>Dashboard</span>
          </a>
          <a routerLink="/coach" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-robot"></i>
            <span>AI Coach</span>
          </a>
          <a routerLink="/workout-plans" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-clipboard-list"></i>
            <span>Programs</span>
          </a>
          <a routerLink="/nutrition" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-utensils"></i>
            <span>Nutrition</span>
          </a>
          <a routerLink="/lifestyle" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-moon"></i>
            <span>Lifestyle</span>
          </a>
          <a routerLink="/workouts" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-calendar-check"></i>
            <span>Workouts</span>
          </a>
          <a routerLink="/exercises" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-book-bookmark"></i>
            <span>Exercises</span>
          </a>
          <a routerLink="/analytics" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-chart-line"></i>
            <span>Analytics</span>
          </a>
          <a routerLink="/progress" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-weight-scale"></i>
            <span>Progress</span>
          </a>
          <a routerLink="/history" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-clock-rotate-left"></i>
            <span>History</span>
          </a>
          <a routerLink="/profile" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
            <i class="fa-solid fa-user-ninja"></i>
            <span>Profile</span>
          </a>
          <a routerLink="/settings" routerLinkActive="active" class="nav-item" (click)="closeMobile()">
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
            <button class="notification-btn" type="button" (click)="toggleNotifications()" title="Notifications">
              <i class="fa-regular fa-bell"></i>
              <span class="notification-badge" *ngIf="notificationService.unreadCount() > 0">
                {{ notificationService.unreadCount() }}
              </span>
            </button>
            <div class="notification-panel" *ngIf="showNotifications()">
              <div class="panel-header">
                <strong>Notifications</strong>
                <span class="badge badge-LEGS">{{ notificationService.unreadCount() }} new</span>
              </div>
              <div class="panel-list">
                <button *ngFor="let item of notificationService.notifications()"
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
          <div class="user-badge" routerLink="/profile" (click)="closeMobile()">
            <div class="user-avatar">{{ getUserInitials() }}</div>
            <div class="user-info">
              <span class="user-name">{{ authService.currentUser()?.fullName || 'Athlete' }}</span>
              <span class="user-role">Member</span>
            </div>
          </div>
          <button class="btn btn-secondary btn-sm logout-btn desktop-only" (click)="logout()" title="Logout">
            <i class="fa-solid fa-arrow-right-from-bracket"></i>
            <span class="btn-text">Logout</span>
          </button>
        </div>
      </div>
    </nav>
  `,
  styles: [`
    .navbar {
      background: rgba(15, 23, 42, 0.92);
      backdrop-filter: blur(16px);
      border-bottom: 1px solid var(--border-color);
      position: sticky;
      top: 0;
      z-index: 100;
    }
    .nav-container {
      max-width: 1600px;
      margin: 0 auto;
      padding: 0.75rem 1rem;
      display: flex;
      align-items: center;
      gap: 0.75rem;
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
      width: 40px;
      height: 40px;
      border-radius: 12px;
      background: linear-gradient(135deg, #10b981 0%, #059669 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      color: white;
      font-size: 1.2rem;
      box-shadow: 0 4px 12px rgba(16, 185, 129, 0.35);
    }
    .brand-text { display: flex; flex-direction: column; }
    .brand-title {
      font-family: var(--font-heading);
      font-size: 1.25rem;
      font-weight: 800;
      letter-spacing: -0.03em;
      color: #fff;
      line-height: 1;
    }
    .brand-title .highlight { color: var(--primary); }
    .brand-sub {
      font-size: 0.62rem;
      letter-spacing: 0.14em;
      color: var(--text-dim);
      font-weight: 700;
    }
    .mobile-toggle {
      display: none;
      margin-left: auto;
      width: 40px;
      height: 40px;
      border-radius: 10px;
      border: 1px solid var(--border-color);
      background: rgba(255, 255, 255, 0.04);
      color: #fff;
      font-size: 1.1rem;
      cursor: pointer;
      align-items: center;
      justify-content: center;
    }
    .nav-links {
      display: flex;
      align-items: center;
      gap: 0.2rem;
      flex: 1;
      min-width: 0;
      overflow-x: auto;
      scrollbar-width: none;
    }
    .nav-links::-webkit-scrollbar { display: none; }
    .nav-item {
      display: flex;
      align-items: center;
      gap: 0.4rem;
      padding: 0.55rem 0.65rem;
      font-size: 0.8rem;
      white-space: nowrap;
      border-radius: var(--radius-md);
      color: var(--text-muted);
      font-weight: 600;
      text-decoration: none;
      transition: all 0.2s ease;
      flex-shrink: 0;
    }
    .nav-item:hover { color: #fff; background: rgba(255, 255, 255, 0.05); }
    .nav-item.active {
      color: #10b981;
      background: rgba(16, 185, 129, 0.12);
      border: 1px solid rgba(16, 185, 129, 0.25);
    }
    .nav-actions {
      display: flex;
      align-items: center;
      gap: 0.65rem;
      margin-left: auto;
      flex-shrink: 0;
    }
    .user-badge {
      display: flex;
      align-items: center;
      gap: 0.55rem;
      padding: 0.3rem 0.55rem;
      border-radius: var(--radius-md);
      background: rgba(255, 255, 255, 0.03);
      border: 1px solid var(--border-color);
      cursor: pointer;
    }
    .user-avatar {
      width: 32px;
      height: 32px;
      border-radius: 50%;
      background: linear-gradient(135deg, #6366f1 0%, #a855f7 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      font-size: 0.78rem;
      font-weight: 700;
      flex-shrink: 0;
    }
    .user-info { display: flex; flex-direction: column; line-height: 1.1; }
    .user-name { font-size: 0.82rem; font-weight: 600; color: #fff; white-space: nowrap; }
    .user-role { font-size: 0.64rem; color: var(--text-dim); }
    .notification-wrap { position: relative; }
    .notification-btn {
      position: relative;
      width: 38px;
      height: 38px;
      border-radius: 50%;
      border: 1px solid var(--border-color);
      background: rgba(255, 255, 255, 0.04);
      color: var(--text-muted);
      font-size: 1rem;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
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
      font-size: 0.65rem;
      font-weight: 800;
      display: flex;
      align-items: center;
      justify-content: center;
      border: 2px solid #0f172a;
    }
    .notification-panel {
      position: absolute;
      top: calc(100% + 10px);
      right: 0;
      width: 340px;
      max-width: min(340px, calc(100vw - 2rem));
      background: var(--bg-card);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      box-shadow: 0 20px 45px rgba(0, 0, 0, 0.55);
      z-index: 200;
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
    .mobile-actions { display: none; }

    @media (max-width: 1280px) {
      .user-info, .btn-text { display: none; }
    }

    @media (max-width: 1100px) {
      .mobile-toggle { display: inline-flex; }
      .nav-actions { margin-left: 0; }
      .desktop-only { display: none; }
      .nav-links {
        display: none;
        position: absolute;
        top: calc(100% + 1px);
        left: 0;
        right: 0;
        flex-direction: column;
        align-items: stretch;
        gap: 0.2rem;
        padding: 0.75rem;
        background: rgba(15, 23, 42, 0.98);
        border-bottom: 1px solid var(--border-color);
        box-shadow: 0 20px 40px rgba(0, 0, 0, 0.45);
        max-height: calc(100vh - 72px);
        overflow-y: auto;
      }
      .nav-links.open { display: flex; }
      .nav-item {
        width: 100%;
        padding: 0.75rem 0.85rem;
        font-size: 0.9rem;
      }
      .mobile-actions {
        display: flex;
        padding-top: 0.5rem;
        margin-top: 0.25rem;
        border-top: 1px solid var(--border-color);
      }
      .mobile-actions .logout-btn { width: 100%; justify-content: center; }
    }

    @media (max-width: 480px) {
      .brand-sub { display: none; }
      .brand-title { font-size: 1.1rem; }
      .brand-icon { width: 36px; height: 36px; font-size: 1rem; }
      .user-badge { padding: 0.2rem; }
      .nav-container { padding: 0.65rem 0.75rem; gap: 0.5rem; }
      .notification-panel { right: -3rem; }
    }
  `]
})
export class NavbarComponent implements OnInit {
  authService = inject(AuthService);
  notificationService = inject(NotificationService);
  private router = inject(Router);

  showNotifications = signal(false);
  mobileOpen = signal(false);

  ngOnInit(): void {
    if (this.authService.isAuthenticated()) {
      this.notificationService.loadNotifications().subscribe({
        error: err => console.error('Failed to load notifications', err)
      });
    }

    this.router.events.pipe(filter(event => event instanceof NavigationEnd)).subscribe(() => {
      this.closeMobile();
      this.showNotifications.set(false);
    });
  }

  toggleMobile(): void {
    this.mobileOpen.update(v => !v);
    if (this.mobileOpen()) {
      this.showNotifications.set(false);
    }
  }

  closeMobile(): void {
    this.mobileOpen.set(false);
  }

  toggleNotifications(): void {
    const opening = !this.showNotifications();
    this.showNotifications.set(opening);
    if (opening) {
      this.closeMobile();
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
    this.closeMobile();
    this.showNotifications.set(false);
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
