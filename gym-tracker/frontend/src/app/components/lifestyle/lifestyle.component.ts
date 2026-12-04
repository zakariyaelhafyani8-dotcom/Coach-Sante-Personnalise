import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AiService } from '../../services/ai.service';
import { LifestyleService } from '../../services/lifestyle.service';
import { DailyActivity, LifestyleAnalyzeRequest, LifestyleAnalyzeResponse, LifestyleRecord, SleepRecord } from '../../models/gym.models';

@Component({
  selector: 'app-lifestyle',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Lifestyle & Recovery</h1>
          <p class="page-subtitle">K-Means lifestyle clustering, sleep tracking and daily activity monitoring</p>
        </div>
        <button class="btn btn-secondary" (click)="loadAll()"><i class="fa-solid fa-rotate"></i> Refresh</button>
      </div>

      <div class="grid grid-cols-2 gap-6 main-grid">
        <div class="card analyze-card">
          <h3><i class="fa-solid fa-brain text-primary"></i> Lifestyle Analysis</h3>
          <p class="card-desc">Fill in your metrics — missing fields are inferred from your health profile.</p>

          <form (ngSubmit)="analyze()">
            <div class="grid grid-cols-2 gap-3">
              <div class="form-group">
                <label class="form-label">Age</label>
                <input class="form-control" type="number" name="age" [(ngModel)]="analysisForm.age" aria-label="Age" min="10" max="100" />
              </div>
              <div class="form-group">
                <label class="form-label">Sleep duration (h)</label>
                <input class="form-control" type="number" step="0.5" name="sleepDuration" [(ngModel)]="analysisForm.sleepDuration" aria-label="Sleep duration in hours" min="0" max="24" />
              </div>
              <div class="form-group">
                <label class="form-label">Sleep quality (0-10)</label>
                <input class="form-control" type="number" name="qualityOfSleep" [(ngModel)]="analysisForm.qualityOfSleep" aria-label="Sleep quality from 0 to 10" min="0" max="10" />
              </div>
              <div class="form-group">
                <label class="form-label">Physical activity (0-100)</label>
                <input class="form-control" type="number" name="physicalActivityLevel" [(ngModel)]="analysisForm.physicalActivityLevel" aria-label="Physical activity level from 0 to 100" min="0" max="100" />
              </div>
              <div class="form-group">
                <label class="form-label">Stress level (0-10)</label>
                <input class="form-control" type="number" name="stressLevel" [(ngModel)]="analysisForm.stressLevel" aria-label="Stress level from 0 to 10" min="0" max="10" />
              </div>
              <div class="form-group">
                <label class="form-label">Resting heart rate</label>
                <input class="form-control" type="number" name="heartRate" [(ngModel)]="analysisForm.heartRate" aria-label="Resting heart rate" min="30" max="220" />
              </div>
              <div class="form-group">
                <label class="form-label">Daily steps</label>
                <input class="form-control" type="number" name="dailySteps" [(ngModel)]="analysisForm.dailySteps" aria-label="Daily steps" min="0" max="100000" />
              </div>
            </div>
            <button class="btn btn-primary" type="submit" [disabled]="analyzing()">
              <i class="fa-solid fa-chart-pie"></i> {{ analyzing() ? 'Analyzing…' : 'Analyze Lifestyle' }}
            </button>
          </form>

          <p *ngIf="error()" class="error-banner">{{ error() }}</p>

          <div *ngIf="result() as res" class="analysis-result">
            <div class="cluster-header">
              <div>
                <span class="cluster-label">{{ res.label || 'Lifestyle cluster' }}</span>
                <small>Cluster {{ res.cluster }} · fit {{ formatScore(res.fit) }}</small>
              </div>
              <span class="badge badge-LEGS" *ngIf="res.cluster !== undefined">K-Means #{{ res.cluster }}</span>
            </div>

            <div class="trait-list">
              <span *ngFor="let trait of res.traits" class="badge badge-BACK">{{ trait }}</span>
            </div>

            <div class="result-grid">
              <div class="result-block">
                <h4 class="text-green"><i class="fa-solid fa-circle-check"></i> Strengths</h4>
                <p *ngFor="let item of res.strengths">• {{ item }}</p>
                <small *ngIf="!res.strengths?.length">None recorded</small>
              </div>
              <div class="result-block">
                <h4 class="text-rose"><i class="fa-solid fa-triangle-exclamation"></i> Risks</h4>
                <p *ngFor="let item of res.risks">• {{ item }}</p>
                <small *ngIf="!res.risks?.length">No significant risk</small>
              </div>
            </div>

            <div class="advice-block" *ngIf="res.advice?.length">
              <h4><i class="fa-solid fa-lightbulb text-amber"></i> Advice</h4>
              <p *ngFor="let item of res.advice">• {{ item }}</p>
            </div>

            <div class="value-grid" *ngIf="valueEntries().length">
              <div *ngFor="let entry of valueEntries()" class="value-chip">
                <span>{{ entry.key }}</span><strong>{{ entry.value }}</strong>
              </div>
            </div>
          </div>
        </div>

        <div class="flex-col gap-4">
          <div class="card tracker-card">
            <h3><i class="fa-solid fa-moon text-secondary"></i> Sleep Tracker</h3>
            <form class="tracker-form" (ngSubmit)="saveSleep()">
              <input class="form-control" type="date" name="sleepDate" [(ngModel)]="sleepForm.recordDate" aria-label="Sleep record date" required />
              <input class="form-control" type="number" step="0.5" name="durationHours" [(ngModel)]="sleepForm.durationHours" aria-label="Sleep duration in hours" min="0" max="24" placeholder="Hours" required />
              <input class="form-control" type="number" name="qualityScore" [(ngModel)]="sleepForm.qualityScore" aria-label="Sleep quality from 0 to 10" min="0" max="10" placeholder="Quality 0-10" required />
              <button class="btn btn-primary btn-sm" type="submit">Add</button>
            </form>
            <div class="tracker-list" tabindex="0" role="region" aria-label="Sleep records">
              <div *ngFor="let s of sleep()" class="tracker-row">
                <span>{{ s.recordDate }}</span>
                <strong>{{ s.durationHours }}h</strong>
                <span class="badge badge-LEGS">Quality {{ s.qualityScore }}/10</span>
                <small *ngIf="s.sleepDisorder">{{ s.sleepDisorder }}</small>
              </div>
              <p *ngIf="sleep().length === 0" class="hint">No sleep records yet.</p>
            </div>
          </div>

          <div class="card tracker-card">
            <h3><i class="fa-solid fa-person-running text-orange"></i> Daily Activity</h3>
            <form class="tracker-form" (ngSubmit)="saveActivity()">
              <input class="form-control" type="date" name="activityDate" [(ngModel)]="activityForm.activityDate" aria-label="Activity date" required />
              <input class="form-control" type="number" name="steps" [(ngModel)]="activityForm.steps" aria-label="Steps" placeholder="Steps" />
              <input class="form-control" type="number" name="activeMinutes" [(ngModel)]="activityForm.activeMinutes" aria-label="Active minutes" placeholder="Active minutes" />
              <button class="btn btn-primary btn-sm" type="submit">Add</button>
            </form>
            <div class="tracker-list" tabindex="0" role="region" aria-label="Activity records">
              <div *ngFor="let a of activity()" class="tracker-row">
                <span>{{ a.activityDate }}</span>
                <strong>{{ a.steps ?? '—' }} steps</strong>
                <span class="badge badge-BACK">{{ a.activeMinutes ?? '—' }} min active</span>
                <small *ngIf="a.stressLevel !== undefined">Stress {{ a.stressLevel }}/10</small>
              </div>
              <p *ngIf="activity().length === 0" class="hint">No activity records yet.</p>
            </div>
          </div>
        </div>
      </div>

      <div class="card history-card">
        <div class="section-header">
          <h3><i class="fa-solid fa-clock-rotate-left text-primary"></i> Past Analysis Records</h3>
          <span class="badge badge-BACK">{{ records().length }}</span>
        </div>
        <div *ngFor="let record of records()" class="record-row">
          <div class="record-top">
            <strong>{{ record.clusterLabel || 'Cluster ' + record.clusterId }}</strong>
            <span class="badge badge-equipment">{{ record.recordedDate }}</span>
            <span class="badge badge-LEGS" *ngIf="record.fitScore !== undefined">fit {{ formatScore(record.fitScore) }}</span>
          </div>
          <div class="record-metrics">
            <span>{{ record.sleepDuration }}h sleep</span>
            <span>Quality {{ record.qualityOfSleep }}/10</span>
            <span>Stress {{ record.stressLevel }}/10</span>
            <span>{{ record.dailySteps }} steps</span>
            <span>{{ record.heartRate }} bpm</span>
          </div>
          <div *ngIf="jsonList(record.adviceJson).length" class="record-advice">
            {{ jsonList(record.adviceJson).join(' · ') }}
          </div>
        </div>
        <p *ngIf="records().length === 0" class="hint">Run a lifestyle analysis to build your history.</p>
      </div>
    </div>
  `,
  styles: [`
    .header-section { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1.5rem; gap: 1rem; }
    .page-title { font-size: 2rem; color: #fff; }
    .page-subtitle { color: var(--text-muted); font-size: 0.95rem; }
    .main-grid { align-items: start; margin-bottom: 1.5rem; }
    .card h3 { font-size: 1.1rem; color: #fff; margin-bottom: 0.35rem; display: flex; align-items: center; gap: 0.5rem; }
    .card-desc { font-size: 0.8rem; color: var(--text-dim); margin-bottom: 1rem; }
    .analyze-card, .tracker-card, .history-card { padding: 1.5rem; }
    .error-banner { color: #f87171; font-size: 0.8rem; margin-top: 0.75rem; }
    .analysis-result { margin-top: 1.25rem; border-top: 1px solid var(--border-color); padding-top: 1rem; }
    .cluster-header { display: flex; align-items: center; justify-content: space-between; }
    .cluster-label { font-size: 1.1rem; font-weight: 800; color: #fff; display: block; }
    .cluster-header small { font-size: 0.75rem; color: var(--text-dim); }
    .trait-list { display: flex; flex-wrap: wrap; gap: 0.4rem; margin: 0.75rem 0; }
    .result-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 1rem; }
    .result-block, .advice-block { background: rgba(255,255,255,0.02); border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 0.75rem 0.9rem; }
    .advice-block { margin-top: 0.75rem; }
    .result-block h4, .advice-block h4 { font-size: 0.85rem; color: #fff; margin-bottom: 0.4rem; display: flex; gap: 0.4rem; align-items: center; }
    .result-block p, .advice-block p { font-size: 0.8rem; color: var(--text-muted); }
    .result-block small { font-size: 0.75rem; color: var(--text-dim); }
    .value-grid { display: flex; flex-wrap: wrap; gap: 0.4rem; margin-top: 0.75rem; }
    .value-chip { background: rgba(139, 92, 246, 0.1); border: 1px solid rgba(139, 92, 246, 0.2); border-radius: var(--radius-sm); padding: 0.3rem 0.5rem; font-size: 0.7rem; display: flex; gap: 0.4rem; }
    .value-chip span { color: var(--text-muted); }
    .value-chip strong { color: #fff; }
    .tracker-form { display: grid; grid-template-columns: 1.2fr 1fr 1fr auto; gap: 0.5rem; margin: 0.75rem 0 1rem; }
    .tracker-form .form-control { padding: 0.55rem 0.7rem; font-size: 0.8rem; }
    .tracker-list { max-height: 230px; overflow-y: auto; }
    .tracker-row { display: flex; align-items: center; gap: 0.75rem; flex-wrap: wrap; border-bottom: 1px solid var(--border-color); padding: 0.55rem 0; font-size: 0.8rem; }
    .tracker-row span:first-child { color: var(--text-dim); }
    .tracker-row strong { color: #fff; }
    .tracker-row small { color: var(--text-dim); }
    .section-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1rem; }
    .record-row { border: 1px solid var(--border-color); background: rgba(255,255,255,0.02); border-radius: var(--radius-md); padding: 0.85rem 1rem; margin-bottom: 0.6rem; }
    .record-top { display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap; }
    .record-top strong { color: #fff; font-size: 0.9rem; }
    .record-metrics { display: flex; gap: 1rem; flex-wrap: wrap; font-size: 0.75rem; color: var(--text-muted); margin-top: 0.5rem; }
    .record-advice { font-size: 0.75rem; color: #38bdf8; margin-top: 0.5rem; }
    .hint { color: var(--text-dim); font-size: 0.85rem; }
    .text-green { color: #38bdf8; }
    .text-rose { color: #fb7185; }
    @media (max-width: 1024px) { .main-grid { grid-template-columns: 1fr; } }
    @media (max-width: 640px) { .result-grid { grid-template-columns: 1fr; } .tracker-form { grid-template-columns: 1fr 1fr; } }
  `]
})
export class LifestyleComponent implements OnInit {
  private aiService = inject(AiService);
  private lifestyleService = inject(LifestyleService);

  records = signal<LifestyleRecord[]>([]);
  sleep = signal<SleepRecord[]>([]);
  activity = signal<DailyActivity[]>([]);
  result = signal<LifestyleAnalyzeResponse | null>(null);
  analyzing = signal(false);
  error = signal<string | null>(null);

  analysisForm: LifestyleAnalyzeRequest = {
    age: 28,
    sleepDuration: 7,
    qualityOfSleep: 7,
    physicalActivityLevel: 50,
    stressLevel: 4,
    heartRate: 70,
    dailySteps: 8000
  };

  sleepForm: SleepRecord = {
    recordDate: new Date().toISOString().substring(0, 10),
    durationHours: 7,
    qualityScore: 7
  };

  activityForm: DailyActivity = {
    activityDate: new Date().toISOString().substring(0, 10),
    steps: 8000,
    activeMinutes: 45
  };

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.lifestyleService.getRecords().subscribe({
      next: records => this.records.set(records),
      error: err => console.error('Failed to load lifestyle records', err)
    });
    this.lifestyleService.getSleep().subscribe({
      next: items => this.sleep.set(items),
      error: err => console.error('Failed to load sleep records', err)
    });
    this.lifestyleService.getActivity().subscribe({
      next: items => this.activity.set(items),
      error: err => console.error('Failed to load activity records', err)
    });
  }

  analyze(): void {
    this.analyzing.set(true);
    this.error.set(null);
    this.aiService.analyzeLifestyle(this.analysisForm).subscribe({
      next: res => {
        this.result.set(res);
        this.analyzing.set(false);
        this.lifestyleService.getRecords().subscribe({ next: records => this.records.set(records) });
      },
      error: err => {
        this.error.set(err?.error?.message || 'Lifestyle analysis failed.');
        this.analyzing.set(false);
      }
    });
  }

  saveSleep(): void {
    this.lifestyleService.addSleep(this.sleepForm).subscribe({
      next: created => {
        this.sleep.update(prev => [created, ...prev]);
        this.sleepForm = {
          recordDate: new Date().toISOString().substring(0, 10),
          durationHours: 7,
          qualityScore: 7
        };
      },
      error: err => console.error('Failed to save sleep record', err)
    });
  }

  saveActivity(): void {
    this.lifestyleService.addActivity(this.activityForm).subscribe({
      next: created => {
        this.activity.update(prev => [created, ...prev]);
        this.activityForm = {
          activityDate: new Date().toISOString().substring(0, 10),
          steps: 8000,
          activeMinutes: 45
        };
      },
      error: err => console.error('Failed to save activity record', err)
    });
  }

  valueEntries(): { key: string; value: string }[] {
    const values = this.result()?.values;
    if (!values) return [];
    return Object.keys(values).map(key => ({ key, value: String(values[key]) }));
  }

  jsonList(value?: string): string[] {
    if (!value) return [];
    try {
      const parsed: unknown = JSON.parse(value);
      return Array.isArray(parsed) ? parsed.map(item => String(item)) : [];
    } catch {
      return [];
    }
  }

  formatScore(value?: number): string {
    return value === undefined ? '—' : value.toFixed(3);
  }
}
