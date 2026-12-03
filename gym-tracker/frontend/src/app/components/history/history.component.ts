import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HistoryService } from '../../services/history.service';
import { HistoryResponse, RecommendationHistory, TimelineEvent } from '../../models/gym.models';

@Component({
  selector: 'app-history',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Activity History</h1>
          <p class="page-subtitle">Unified timeline of workouts, AI recommendations, lifestyle analyses and progress entries</p>
        </div>
        <button class="btn btn-secondary" (click)="loadHistory()"><i class="fa-solid fa-rotate"></i> Refresh</button>
      </div>

      <div class="grid grid-cols-3 gap-4 summary-grid">
        <div class="card stat-card">
          <span class="stat-label">Timeline Events</span>
          <span class="stat-value">{{ count(history()?.timeline?.length) }}</span>
          <span class="stat-meta">Recorded activities</span>
        </div>
        <div class="card stat-card">
          <span class="stat-label">AI Recommendations</span>
          <span class="stat-value">{{ count(history()?.recommendations?.length) }}</span>
          <span class="stat-meta">Saved ML responses</span>
        </div>
        <div class="card stat-card">
          <span class="stat-label">Event Types</span>
          <span class="stat-value">{{ count(types().length - 1) }}</span>
          <span class="stat-meta">Distinct sources</span>
        </div>
      </div>

      <div class="card timeline-card">
        <div class="section-header">
          <h3><i class="fa-solid fa-timeline text-primary"></i> Timeline</h3>
          <div class="filter-pills">
            <button *ngFor="let type of types()" class="pill" [class.active]="selectedType() === type" (click)="selectType(type)">
              {{ type === 'ALL' ? 'All' : type }}
            </button>
          </div>
        </div>

        <div class="timeline">
          <div *ngFor="let event of filteredTimeline()" class="timeline-row">
            <div class="timeline-icon" [ngClass]="'type-' + event.type">
              <i class="fa-solid" [ngClass]="iconFor(event.type)"></i>
            </div>
            <div class="timeline-content">
              <div class="timeline-top">
                <strong>{{ event.title }}</strong>
                <span class="badge badge-equipment">{{ event.type }}</span>
                <small>{{ formatDate(event.timestamp) }}</small>
              </div>
              <p *ngIf="event.details">{{ event.details }}</p>
            </div>
          </div>
          <p *ngIf="filteredTimeline().length === 0" class="hint">No events match this filter yet.</p>
        </div>
      </div>

      <div class="card recommendations-card">
        <div class="section-header">
          <h3><i class="fa-solid fa-microchip text-secondary"></i> Recommendation Archive</h3>
          <span class="badge badge-BACK">{{ count(history()?.recommendations?.length) }}</span>
        </div>
        <details *ngFor="let rec of history()?.recommendations" class="rec-details">
          <summary>
            <span class="badge badge-LEGS">{{ rec.serviceType }}</span>
            <strong>{{ rec.summary || 'Recommendation' }}</strong>
            <small>{{ formatDate(rec.createdAt) }}</small>
          </summary>
          <div class="payload-grid">
            <div>
              <h4>Request</h4>
              <pre>{{ rec.requestPayload || '—' }}</pre>
            </div>
            <div>
              <h4>Response</h4>
              <pre>{{ rec.responsePayload || '—' }}</pre>
            </div>
          </div>
        </details>
        <p *ngIf="!history()?.recommendations?.length" class="hint">No AI recommendations saved yet.</p>
      </div>
    </div>
  `,
  styles: [`
    .header-section { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1.5rem; gap: 1rem; }
    .page-title { font-size: 2rem; color: #fff; }
    .page-subtitle { color: var(--text-muted); font-size: 0.95rem; }
    .summary-grid { margin-bottom: 1.5rem; }
    .stat-card { display: flex; flex-direction: column; gap: 0.2rem; padding: 1.25rem; }
    .stat-label { font-size: 0.75rem; font-weight: 700; text-transform: uppercase; color: var(--text-muted); letter-spacing: 0.05em; }
    .stat-value { font-family: var(--font-heading); font-size: 1.75rem; font-weight: 800; color: #fff; }
    .stat-meta { font-size: 0.7rem; color: var(--text-dim); }
    .timeline-card, .recommendations-card { padding: 1.5rem; margin-bottom: 1.5rem; }
    .section-header { display: flex; align-items: center; justify-content: space-between; gap: 1rem; flex-wrap: wrap; margin-bottom: 1rem; }
    .section-header h3 { font-size: 1.1rem; color: #fff; display: flex; align-items: center; gap: 0.5rem; }
    .filter-pills { display: flex; gap: 0.4rem; flex-wrap: wrap; }
    .pill { background: rgba(255,255,255,0.05); border: 1px solid var(--border-color); color: var(--text-muted); border-radius: 9999px; padding: 0.3rem 0.65rem; font-size: 0.7rem; cursor: pointer; }
    .pill.active { background: var(--primary); color: #03202e; border-color: var(--primary); }
    .timeline { border-left: 2px solid var(--border-color); margin-left: 1rem; padding-left: 1.5rem; }
    .timeline-row { position: relative; padding-bottom: 1.25rem; }
    .timeline-icon { position: absolute; left: -2.35rem; top: 0; width: 30px; height: 30px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 0.75rem; background: rgba(139, 92, 246, 0.15); color: #a78bfa; border: 1px solid rgba(139, 92, 246, 0.3); }
    .type-WORKOUT { background: rgba(56, 189, 248, 0.15); color: #38bdf8; border-color: rgba(56, 189, 248, 0.3); }
    .type-PROGRESS { background: rgba(245,158,11,0.15); color: #fbbf24; border-color: rgba(245,158,11,0.3); }
    .type-LIFESTYLE { background: rgba(249,115,22,0.15); color: #fb923c; border-color: rgba(249,115,22,0.3); }
    .timeline-content { background: rgba(255,255,255,0.02); border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 0.75rem 1rem; }
    .timeline-top { display: flex; align-items: center; gap: 0.6rem; flex-wrap: wrap; }
    .timeline-top strong { color: #fff; font-size: 0.9rem; }
    .timeline-top small { color: var(--text-dim); font-size: 0.7rem; margin-left: auto; }
    .timeline-content p { font-size: 0.8rem; color: var(--text-muted); margin-top: 0.35rem; }
    .hint { color: var(--text-dim); font-size: 0.85rem; padding: 0.75rem 0; }
    .rec-details { border: 1px solid var(--border-color); border-radius: var(--radius-md); background: rgba(255,255,255,0.02); margin-bottom: 0.5rem; padding: 0.75rem 1rem; }
    .rec-details summary { cursor: pointer; display: flex; align-items: center; gap: 0.6rem; list-style: none; }
    .rec-details summary::-webkit-details-marker { display: none; }
    .rec-details summary strong { color: #fff; font-size: 0.85rem; }
    .rec-details summary small { margin-left: auto; color: var(--text-dim); font-size: 0.7rem; }
    .payload-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 1rem; margin-top: 0.75rem; }
    .payload-grid h4 { font-size: 0.75rem; color: var(--text-muted); text-transform: uppercase; }
    .payload-grid pre { background: var(--bg-input); border: 1px solid var(--border-color); border-radius: var(--radius-sm); padding: 0.6rem; font-size: 0.7rem; color: var(--text-muted); max-height: 220px; overflow: auto; white-space: pre-wrap; word-break: break-word; }
    @media (max-width: 768px) { .payload-grid { grid-template-columns: 1fr; } .grid-cols-3 { grid-template-columns: 1fr !important; } }
  `]
})
export class HistoryComponent implements OnInit {
  private historyService = inject(HistoryService);

  history = signal<HistoryResponse | null>(null);
  selectedType = signal('ALL');

  types = computed(() => {
    const events = this.history()?.timeline || [];
    const unique = Array.from(new Set(events.map(event => event.type)));
    return ['ALL', ...unique.sort()];
  });

  filteredTimeline = computed(() => {
    const events = this.history()?.timeline || [];
    const type = this.selectedType();
    return type === 'ALL' ? events : events.filter(event => event.type === type);
  });

  ngOnInit(): void {
    this.loadHistory();
  }

  loadHistory(): void {
    this.historyService.getHistory().subscribe({
      next: history => this.history.set(history),
      error: err => console.error('Failed to load history', err)
    });
  }

  selectType(type: string): void {
    this.selectedType.set(type);
  }

  iconFor(type: string): string {
    const icons: Record<string, string> = {
      WORKOUT: 'fa-dumbbell',
      AI_NLP_EXERCISE: 'fa-robot',
      AI_EXERCISE: 'fa-bolt',
      AI_NUTRITION: 'fa-utensils',
      AI_LIFESTYLE: 'fa-brain',
      LIFESTYLE: 'fa-moon',
      PROGRESS: 'fa-chart-line'
    };
    return icons[type] || 'fa-circle';
  }

  formatDate(value?: string): string {
    if (!value) return '';
    const date = new Date(value);
    return isNaN(date.getTime()) ? value : date.toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' });
  }

  count(value: number | null | undefined): string {
    return value === null || value === undefined || value < 0 ? '—' : String(value);
  }

  trackRecommendation(_index: number, rec: RecommendationHistory): number {
    return rec.id;
  }

  trackEvent(_index: number, event: TimelineEvent): string {
    return `${event.type}-${event.referenceId}-${event.timestamp}`;
  }
}
