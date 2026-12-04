import { Component, ElementRef, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Chart, registerables } from 'chart.js';
import { ProgressService } from '../../services/progress.service';
import { ProgressRecord } from '../../models/gym.models';

Chart.register(...registerables);

@Component({
  selector: 'app-progress',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Body Progress</h1>
          <p class="page-subtitle">Track weight, body fat and measurements over time</p>
        </div>
        <button class="btn btn-primary" (click)="toggleForm()">
          <i class="fa-solid fa-plus"></i> Add Measurement
        </button>
      </div>

      <div class="grid grid-cols-4 gap-4 stats-grid">
        <div class="card stat-card">
          <span class="stat-label">Latest Weight</span>
          <span class="stat-value">{{ latest()?.weightKg || '—' }} <small>kg</small></span>
          <span class="stat-meta">{{ latest()?.recordDate || 'No record' }}</span>
        </div>
        <div class="card stat-card">
          <span class="stat-label">Total Change</span>
          <span class="stat-value" [class.negative]="weightChange() < 0">
            <ng-container *ngIf="records().length > 1; else notEnough">{{ formatSigned(weightChange()) }} <small>kg</small></ng-container>
            <ng-template #notEnough>—</ng-template>
          </span>
          <span class="stat-meta">{{ records().length > 1 ? 'Since first measurement' : 'Not enough data' }}</span>
        </div>
        <div class="card stat-card">
          <span class="stat-label">Body Fat</span>
          <span class="stat-value">{{ latest()?.bodyFatPct || '—' }} <small>%</small></span>
          <span class="stat-meta">Latest reading</span>
        </div>
        <div class="card stat-card">
          <span class="stat-label">Waist</span>
          <span class="stat-value">{{ latest()?.waistCm || '—' }} <small>cm</small></span>
          <span class="stat-meta">Latest reading</span>
        </div>
      </div>

      <div class="card form-card" *ngIf="showForm()">
        <h3><i class="fa-solid fa-ruler text-primary"></i> New Measurement</h3>
        <form (ngSubmit)="saveRecord()">
          <div class="grid grid-cols-4 gap-3">
            <div class="form-group">
              <label class="form-label">Date</label>
              <input class="form-control" type="date" name="recordDate" [(ngModel)]="newRecord.recordDate" required />
            </div>
            <div class="form-group">
              <label class="form-label">Weight (kg)</label>
              <input class="form-control" type="number" step="0.1" name="weightKg" [(ngModel)]="newRecord.weightKg" min="0.1" required />
            </div>
            <div class="form-group">
              <label class="form-label">Body fat (%)</label>
              <input class="form-control" type="number" step="0.1" name="bodyFatPct" [(ngModel)]="newRecord.bodyFatPct" />
            </div>
            <div class="form-group">
              <label class="form-label">Waist (cm)</label>
              <input class="form-control" type="number" step="0.1" name="waistCm" [(ngModel)]="newRecord.waistCm" />
            </div>
            <div class="form-group">
              <label class="form-label">Chest (cm)</label>
              <input class="form-control" type="number" step="0.1" name="chestCm" [(ngModel)]="newRecord.chestCm" />
            </div>
            <div class="form-group">
              <label class="form-label">Arm (cm)</label>
              <input class="form-control" type="number" step="0.1" name="armCm" [(ngModel)]="newRecord.armCm" />
            </div>
            <div class="form-group col-span-2">
              <label class="form-label">Notes</label>
              <input class="form-control" type="text" name="notes" [(ngModel)]="newRecord.notes" />
            </div>
          </div>
          <div class="flex justify-end gap-2">
            <button type="button" class="btn btn-secondary" (click)="toggleForm()">Cancel</button>
            <button type="submit" class="btn btn-primary" [disabled]="saving() || !newRecord.weightKg">
              {{ saving() ? 'Saving…' : 'Save Measurement' }}
            </button>
          </div>
        </form>
      </div>

      <div class="card chart-card" *ngIf="records().length > 1">
        <h3><i class="fa-solid fa-chart-line text-primary"></i> Weight Trend</h3>
        <div class="chart-container"><canvas #weightChartCanvas></canvas></div>
      </div>

      <div class="card history-card">
        <div class="section-header">
          <h3><i class="fa-solid fa-clock-rotate-left text-primary"></i> Measurement History</h3>
          <span class="badge badge-BACK">{{ records().length }}</span>
        </div>
        <div class="table-scroll" tabindex="0" role="region" aria-label="Measurement history table" *ngIf="records().length > 0">
        <table class="progress-table">
          <thead>
            <tr>
              <th>Date</th><th>Weight</th><th>Body fat</th><th>Waist</th><th>Chest</th><th>Arm</th><th>Notes</th><th></th>
            </tr>
          </thead>
          <tbody>
            <tr *ngFor="let record of records()">
              <td>{{ record.recordDate }}</td>
              <td class="bold-weight">{{ record.weightKg }} kg</td>
              <td>{{ record.bodyFatPct || '—' }}</td>
              <td>{{ record.waistCm || '—' }}</td>
              <td>{{ record.chestCm || '—' }}</td>
              <td>{{ record.armCm || '—' }}</td>
              <td class="notes-cell">{{ record.notes || '—' }}</td>
              <td><button class="btn btn-danger btn-sm" (click)="deleteRecord(record.id!)" title="Delete"><i class="fa-solid fa-trash"></i></button></td>
            </tr>
          </tbody>
        </table>
        </div>
        <p *ngIf="records().length === 0" class="hint">No measurements yet. Add your first weight entry to start tracking.</p>
      </div>
    </div>
  `,
  styles: [`
    .header-section { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1.5rem; gap: 1rem; }
    .page-title { font-size: 2rem; color: #fff; }
    .page-subtitle { color: var(--text-muted); font-size: 0.95rem; }
    .stats-grid { margin-bottom: 1.5rem; }
    .stat-card { display: flex; flex-direction: column; gap: 0.2rem; padding: 1.25rem; }
    .stat-label { font-size: 0.75rem; font-weight: 700; text-transform: uppercase; color: var(--text-muted); letter-spacing: 0.05em; }
    .stat-value { font-family: var(--font-heading); font-size: 1.75rem; font-weight: 800; color: #fff; }
    .stat-value small { font-size: 0.9rem; color: var(--text-muted); }
    .stat-value.negative { color: #38bdf8; }
    .stat-meta { font-size: 0.7rem; color: var(--text-dim); }
    .form-card, .chart-card, .history-card { padding: 1.5rem; margin-bottom: 1.5rem; }
    .card h3, .section-header h3 { font-size: 1.1rem; color: #fff; display: flex; align-items: center; gap: 0.5rem; }
    .section-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1rem; }
    .col-span-2 { grid-column: span 2; }
    .chart-container { position: relative; height: 300px; margin-top: 1rem; }
    .table-scroll { overflow-x: auto; -webkit-overflow-scrolling: touch; }
    .progress-table { width: 100%; min-width: 620px; border-collapse: collapse; font-size: 0.85rem; }
    .progress-table th { text-align: left; color: var(--text-dim); font-size: 0.75rem; text-transform: uppercase; border-bottom: 1px solid var(--border-color); padding: 0.6rem 0.5rem; }
    .progress-table td { border-bottom: 1px solid rgba(255,255,255,0.04); padding: 0.65rem 0.5rem; color: var(--text-muted); }
    .bold-weight { color: #38bdf8 !important; font-weight: 700; }
    .notes-cell { max-width: 200px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .hint { color: var(--text-dim); font-size: 0.85rem; padding: 0.75rem 0; }
    @media (max-width: 1024px) { .grid-cols-4 { grid-template-columns: repeat(2, 1fr) !important; } }
    @media (max-width: 640px) { .grid-cols-4 { grid-template-columns: 1fr !important; } .col-span-2 { grid-column: auto; } }
  `]
})
export class ProgressComponent implements OnInit {
  private progressService = inject(ProgressService);

  @ViewChild('weightChartCanvas') chartCanvas!: ElementRef<HTMLCanvasElement>;

  records = signal<ProgressRecord[]>([]);
  showForm = signal(false);
  saving = signal(false);

  latest = computed<ProgressRecord | null>(() => this.records()[0] || null);
  weightChange = computed(() => {
    const items = this.records();
    if (items.length < 2) return 0;
    return items[0].weightKg - items[items.length - 1].weightKg;
  });

  newRecord: ProgressRecord = this.emptyRecord();
  private chart: Chart | null = null;

  ngOnInit(): void {
    this.loadRecords();
  }

  private emptyRecord(): ProgressRecord {
    return {
      recordDate: new Date().toISOString().substring(0, 10),
      weightKg: 0,
      bodyFatPct: undefined,
      waistCm: undefined,
      chestCm: undefined,
      armCm: undefined,
      notes: ''
    };
  }

  loadRecords(): void {
    this.progressService.getRecords().subscribe({
      next: records => {
        this.records.set([...records].sort((a, b) => (b.recordDate || '').localeCompare(a.recordDate || '')));
        setTimeout(() => this.renderChart(), 50);
      },
      error: err => console.error('Failed to load progress records', err)
    });
  }

  toggleForm(): void {
    if (!this.showForm()) this.newRecord = this.emptyRecord();
    this.showForm.update(value => !value);
  }

  saveRecord(): void {
    this.saving.set(true);
    this.progressService.addRecord(this.newRecord).subscribe({
      next: created => {
        this.records.update(prev => [created, ...prev].sort((a, b) => (b.recordDate || '').localeCompare(a.recordDate || '')));
        this.saving.set(false);
        this.showForm.set(false);
        setTimeout(() => this.renderChart(), 50);
      },
      error: err => {
        console.error('Failed to save progress record', err);
        this.saving.set(false);
      }
    });
  }

  deleteRecord(id: number): void {
    if (!confirm('Delete this measurement?')) return;
    this.progressService.deleteRecord(id).subscribe({
      next: () => {
        this.records.update(prev => prev.filter(record => record.id !== id));
        setTimeout(() => this.renderChart(), 50);
      },
      error: err => console.error('Failed to delete progress record', err)
    });
  }

  renderChart(): void {
    if (!this.chartCanvas || this.records().length < 2) return;
    if (this.chart) this.chart.destroy();

    const items = [...this.records()].sort((a, b) => (a.recordDate || '').localeCompare(b.recordDate || ''));
    const ctx = this.chartCanvas.nativeElement.getContext('2d');
    if (!ctx) return;

    this.chart = new Chart(ctx, {
      type: 'line',
      data: {
        labels: items.map(item => item.recordDate),
        datasets: [{
          label: 'Weight (kg)',
          data: items.map(item => item.weightKg),
          borderColor: '#38bdf8',
          backgroundColor: 'rgba(56, 189, 248, 0.12)',
          fill: true,
          tension: 0.35,
          pointBackgroundColor: '#38bdf8',
          pointRadius: 4
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { labels: { color: '#94a3b8' } },
          tooltip: {
            callbacks: {
              afterLabel: context => {
                const item = items[context.dataIndex];
                return item.bodyFatPct !== undefined ? `Body fat: ${item.bodyFatPct}%` : '';
              }
            }
          }
        },
        scales: {
          x: { grid: { color: 'rgba(148,163,184,0.12)' }, ticks: { color: '#8496ad' } },
          y: { grid: { color: 'rgba(148,163,184,0.12)' }, ticks: { color: '#8496ad' } }
        }
      }
    });
  }

  formatSigned(value: number): string {
    const rounded = Math.round(value * 10) / 10;
    return rounded > 0 ? `+${rounded}` : `${rounded}`;
  }
}
