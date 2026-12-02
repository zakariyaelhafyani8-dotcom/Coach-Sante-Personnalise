import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ProgramService } from '../../services/program.service';
import { ProgramEditorComponent } from './program-editor.component';
import {
  Program,
  ProgramAdaptation,
  ProgramDay,
  ProgramEvaluation,
  ProgramFeedback,
  ProgramRequest,
  ProgramSummary
} from '../../models/gym.models';

@Component({
  selector: 'app-programs',
  standalone: true,
  imports: [CommonModule, FormsModule, ProgramEditorComponent],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Program Builder</h1>
          <p class="page-subtitle">Generate a structured 4-week mesocycle, log sessions and adapt it with feedback</p>
        </div>
        <button class="btn btn-primary" (click)="showGenerate.set(!showGenerate())">
          <i class="fa-solid fa-wand-magic-sparkles"></i>
          {{ showGenerate() ? 'Close' : 'New Program' }}
        </button>
      </div>

      <div class="program-layout">
        <aside class="program-sidebar">
          <div class="card">
            <div class="section-header">
              <h3><i class="fa-solid fa-layer-group text-primary"></i> My Programs</h3>
              <span class="badge badge-BACK">{{ programs().length }}</span>
            </div>
            <div *ngIf="programs().length === 0" class="empty-mini">No programs yet.</div>
            <button *ngFor="let p of programs()" type="button" class="program-row"
                    [class.selected]="selected()?.id === p.id" (click)="selectProgram(p.id)">
              <div class="program-row-top">
                <strong>{{ p.title }}</strong>
                <span class="status-pill" [ngClass]="'status-' + p.status">{{ p.status }}</span>
              </div>
              <div class="program-row-meta">
                {{ p.split || 'split' }} · {{ p.daysPerWeek }} days · {{ p.weeks }} weeks · v{{ p.currentVersionNumber }}
              </div>
            </button>
          </div>
        </aside>

        <section class="program-main">
          <div class="card generate-card" *ngIf="showGenerate()">
            <h3><i class="fa-solid fa-bolt text-primary"></i> Generate Mesocycle</h3>
            <form (ngSubmit)="generate()">
              <div class="form-group">
                <label class="form-label">Goal / prompt</label>
                <textarea class="form-control" name="request" rows="3" [(ngModel)]="form.request"
                          placeholder="e.g. intermediate hypertrophy, dumbbells at home, no barbell, 4 days"></textarea>
              </div>
              <div class="grid grid-cols-3 gap-3">
                <div class="form-group">
                  <label class="form-label">Goal</label>
                  <select class="form-control" name="goal" [(ngModel)]="form.goal">
                    <option value="">Infer from profile</option>
                    <option value="muscle_gain">Muscle gain</option>
                    <option value="weight_loss">Weight loss</option>
                    <option value="strength">Strength</option>
                    <option value="general_fitness">General fitness</option>
                  </select>
                </div>
                <div class="form-group">
                  <label class="form-label">Experience</label>
                  <select class="form-control" name="experienceLevel" [(ngModel)]="form.experienceLevel">
                    <option value="">Infer from profile</option>
                    <option value="beginner">Beginner</option>
                    <option value="intermediate">Intermediate</option>
                    <option value="advanced">Advanced</option>
                  </select>
                </div>
                <div class="form-group">
                  <label class="form-label">Split</label>
                  <select class="form-control" name="split" [(ngModel)]="form.split">
                    <option value="">Auto</option>
                    <option value="full_body">Full body</option>
                    <option value="upper_lower">Upper / Lower</option>
                    <option value="push_pull_legs">Push / Pull / Legs</option>
                  </select>
                </div>
                <div class="form-group">
                  <label class="form-label">Days / week</label>
                  <input class="form-control" type="number" name="daysPerWeek" min="1" max="7" [(ngModel)]="form.daysPerWeek" />
                </div>
                <div class="form-group">
                  <label class="form-label">Session minutes</label>
                  <input class="form-control" type="number" name="sessionDurationMinutes" min="20" max="180" [(ngModel)]="form.sessionDurationMinutes" />
                </div>
                <div class="form-group">
                  <label class="form-label">Weeks</label>
                  <input class="form-control" type="number" name="weeks" min="1" max="12" [(ngModel)]="form.weeks" />
                </div>
              </div>
              <div class="grid grid-cols-3 gap-3">
                <div class="form-group">
                  <label class="form-label">Available equipment (comma separated)</label>
                  <input class="form-control" name="equipment" [(ngModel)]="equipmentText" placeholder="dumbbell, bodyweight" />
                </div>
                <div class="form-group">
                  <label class="form-label">Excluded equipment</label>
                  <input class="form-control" name="excludedEquipment" [(ngModel)]="excludedEquipmentText" placeholder="barbell" />
                </div>
                <div class="form-group">
                  <label class="form-label">Excluded muscles / injuries</label>
                  <input class="form-control" name="excludedMuscles" [(ngModel)]="excludedMusclesText" placeholder="chest, lower back" />
                </div>
              </div>
              <button class="btn btn-primary" type="submit" [disabled]="generating() || !form.request">
                <i class="fa-solid fa-bolt"></i> {{ generating() ? 'Building program…' : 'Generate Program' }}
              </button>
            </form>
            <p *ngIf="error()" class="error-banner">{{ error() }}</p>
          </div>

          <div *ngIf="selected() as program" class="card detail-card">
            <div class="detail-head">
              <div>
                <h2>{{ program.title }}</h2>
                <div class="detail-meta">
                  <span class="badge badge-LEGS">{{ program.goal || 'general' }}</span>
                  <span>{{ program.split }}</span>
                  <span>{{ program.daysPerWeek }} days / week</span>
                  <span>{{ program.weeks }} weeks</span>
                  <span>version {{ program.version?.versionNumber || program.currentVersionNumber }}</span>
                  <span class="origin-pill" *ngIf="program.version?.origin">{{ formatOrigin(program.version?.origin) }}</span>
                  <span class="status-pill" [ngClass]="'status-' + program.status">{{ program.status }}</span>
                </div>
              </div>
              <div class="detail-actions">
                <button *ngIf="!isViewingHistorical()" class="btn btn-primary btn-sm" (click)="editing.set(!editing())" [disabled]="busy()">
                  <i class="fa-solid" [ngClass]="editing() ? 'fa-xmark' : 'fa-pen-to-square'"></i>
                  {{ editing() ? 'Close Editor' : 'Edit Program' }}
                </button>
                <button class="btn btn-secondary btn-sm" (click)="evaluate()" [disabled]="busy()">
                  <i class="fa-solid fa-chart-line"></i> Evaluate
                </button>
                <button class="btn btn-secondary btn-sm" (click)="toggleStatus()" [disabled]="busy()">
                  <i class="fa-solid" [ngClass]="program.status === 'ACTIVE' ? 'fa-pause' : 'fa-play'"></i>
                  {{ program.status === 'ACTIVE' ? 'Pause' : 'Activate' }}
                </button>
                <button class="btn btn-danger btn-sm" (click)="removeProgram()" [disabled]="busy()">
                  <i class="fa-solid fa-trash"></i>
                </button>
              </div>
            </div>

            <div class="readonly-banner" *ngIf="isViewingHistorical()">
              <span>
                <i class="fa-solid fa-lock"></i>
                Viewing historical version v{{ program.version?.versionNumber }} (read-only). Only current version v{{ program.currentVersionNumber }} is editable.
              </span>
              <button type="button" class="btn btn-secondary btn-sm" (click)="selectVersion(program.currentVersionNumber)">
                Return to v{{ program.currentVersionNumber }}
              </button>
            </div>

            <div class="version-strip" *ngIf="program.versions && program.versions.length > 1">
              <span class="strip-label">Versions:</span>
              <button *ngFor="let v of program.versions" type="button" class="chip"
                      [class.chip-active]="program.version?.versionNumber === v.versionNumber"
                      (click)="selectVersion(v.versionNumber)">
                v{{ v.versionNumber }}<span *ngIf="v.origin"> · {{ shortOrigin(v.origin) }}</span>
              </button>
            </div>

            <div class="week-strip">
              <span class="strip-label">Week:</span>
              <button *ngFor="let w of weeksArray()" type="button" class="chip" [class.chip-active]="selectedWeek() === w"
                      (click)="selectedWeek.set(w)">{{ w }}</button>
              <span class="deload-note" *ngIf="program.version?.deloadWeek">
                <i class="fa-solid fa-flag"></i> Week {{ program.version?.deloadWeek }} = deload + reassessment
              </span>
            </div>

            <div class="volume-strip" *ngIf="volumeEntries().length">
              <span class="strip-label">Weekly sets:</span>
              <span *ngFor="let entry of volumeEntries()" class="volume-chip">{{ entry.key }} {{ entry.value }}</span>
            </div>

            <div class="days-grid">
              <div *ngFor="let day of days()" class="day-card">
                <div class="day-head">
                  <div>
                    <h4>{{ day.name }}</h4>
                    <div class="day-meta">
                      <span *ngIf="day.estimatedDurationMinutes"><i class="fa-solid fa-clock"></i> {{ day.estimatedDurationMinutes }} min</span>
                      <span *ngIf="day.focusMuscles?.length">{{ day.focusMuscles?.join(' · ') }}</span>
                    </div>
                  </div>
                  <button class="btn btn-primary btn-sm" type="button" (click)="startDay(day)">
                    <i class="fa-solid fa-play"></i> Start
                  </button>
                </div>

                <div *ngFor="let ex of day.exercises" class="exercise-row">
                  <img *ngIf="ex.imageUrl" class="ex-thumb" [src]="ex.imageUrl" [alt]="ex.exerciseName" (error)="onImageError($event)" />
                  <div class="ex-body">
                    <div class="ex-title-line">
                      <strong>{{ ex.exerciseName }}</strong>
                      <span class="ex-tag" *ngIf="ex.isCompound">compound</span>
                    </div>
                    <div class="ex-prescription">
                      {{ ex.sets }} × {{ ex.repsMin }}-{{ ex.repsMax }} reps
                      <span *ngIf="ex.rir !== undefined && ex.rir !== null"> · RIR {{ ex.rir }}</span>
                      · rest {{ ex.restSeconds }}s
                      <span *ngIf="ex.equipment"> · {{ ex.equipment }}</span>
                    </div>
                    <div class="ex-note" *ngIf="ex.progressionNote">{{ ex.progressionNote }}</div>
                  </div>
                </div>
                <div *ngIf="!day.exercises.length" class="empty-mini">No exercises matched the filters for this day.</div>
              </div>
            </div>

            <div class="assumptions" *ngIf="program.version?.assumptions?.length">
              <strong><i class="fa-solid fa-circle-info"></i> Assumptions</strong>
              <ul>
                <li *ngFor="let note of program.version?.assumptions">{{ note }}</li>
              </ul>
            </div>
          </div>

          <app-program-editor
            *ngIf="selected() && editing() && !isViewingHistorical()"
            [program]="selected()!"
            (saved)="onProgramEdited($event)"
            (cancelled)="editing.set(false)"
            (reloadRequested)="reloadCurrentProgram()">
          </app-program-editor>

          <div class="card eval-card" *ngIf="evaluation() as eval">
            <div class="section-header">
              <h3><i class="fa-solid fa-chart-simple text-primary"></i> Reassessment</h3>
              <span class="reco-pill" [ngClass]="'reco-' + eval.recommendation">{{ eval.recommendation }}</span>
            </div>
            <div class="metric-grid">
              <div class="metric"><span>Completed</span><strong>{{ eval.completedSessions }} / {{ eval.plannedSessions }}</strong></div>
              <div class="metric"><span>Adherence</span><strong>{{ eval.adherencePct }}%</strong></div>
              <div class="metric"><span>Difficulty</span><strong>{{ eval.averageDifficulty ?? '—' }}</strong></div>
              <div class="metric"><span>Pain</span><strong>{{ eval.averagePain ?? '—' }}</strong></div>
              <div class="metric"><span>Completion</span><strong>{{ eval.averageCompletionPct ?? '—' }}%</strong></div>
            </div>
            <ul class="reasons">
              <li *ngFor="let reason of eval.reasons">{{ reason }}</li>
            </ul>
            <div class="eval-actions">
              <span class="due-note" *ngIf="eval.reassessmentDue"><i class="fa-solid fa-bell"></i> Monthly reassessment is due.</span>
              <button class="btn btn-primary btn-sm" (click)="reassess()" [disabled]="busy()">
                <i class="fa-solid fa-rotate"></i> Reassess & create next version
              </button>
            </div>
          </div>

          <div class="card feedback-card" *ngIf="selected()">
            <h3><i class="fa-solid fa-comment-dots text-primary"></i> Session Feedback</h3>
            <form (ngSubmit)="sendFeedback()">
              <div class="grid grid-cols-3 gap-3">
                <div class="form-group">
                  <label class="form-label">Week</label>
                  <input class="form-control" type="number" name="fbWeek" min="1" [(ngModel)]="feedback.weekIndex" />
                </div>
                <div class="form-group">
                  <label class="form-label">Day</label>
                  <input class="form-control" type="number" name="fbDay" min="1" [(ngModel)]="feedback.dayIndex" />
                </div>
                <div class="form-group">
                  <label class="form-label">Difficulty (1-10)</label>
                  <input class="form-control" type="number" name="fbDifficulty" min="1" max="10" [(ngModel)]="feedback.difficulty" />
                </div>
                <div class="form-group">
                  <label class="form-label">Pain (0-10)</label>
                  <input class="form-control" type="number" name="fbPain" min="0" max="10" [(ngModel)]="feedback.painLevel" />
                </div>
                <div class="form-group">
                  <label class="form-label">Completion %</label>
                  <input class="form-control" type="number" name="fbCompletion" min="0" max="100" [(ngModel)]="feedback.completionPct" />
                </div>
                <div class="form-group">
                  <label class="form-label">Notes</label>
                  <input class="form-control" name="fbNotes" [(ngModel)]="feedback.notes" placeholder="Sleep, pain location, energy…" />
                </div>
              </div>
              <button class="btn btn-secondary" type="submit" [disabled]="busy()">
                <i class="fa-solid fa-paper-plane"></i> Save feedback ({{ feedbackList().length }} recorded)
              </button>
            </form>
          </div>

          <div class="card adaptation-card" *ngIf="adaptations().length">
            <h3><i class="fa-solid fa-clock-rotate-left text-primary"></i> Version &amp; Adaptation History</h3>
            <div *ngFor="let item of adaptations()" class="adaptation-row">
              <div>
                <div class="adaptation-title">
                  <strong>v{{ item.fromVersion }} → v{{ item.toVersion }}</strong>
                  <span class="origin-pill" *ngIf="item.origin">{{ formatOrigin(item.origin) }}</span>
                </div>
                <p>{{ item.reason }}</p>
              </div>
              <span class="adaptation-date">{{ item.createdAt | date:'short' }}</span>
            </div>
          </div>
        </section>
      </div>
    </div>
  `,
  styles: [`
    .program-layout { display: grid; grid-template-columns: 320px 1fr; gap: 1.25rem; align-items: start; }
    .program-sidebar { position: sticky; top: 90px; }
    .program-main { display: flex; flex-direction: column; gap: 1.25rem; }
    .program-row { width: 100%; text-align: left; background: transparent; border: 1px solid var(--border-color); border-radius: 10px; padding: 0.75rem; margin-bottom: 0.6rem; color: var(--text-main); cursor: pointer; }
    .program-row:hover { border-color: var(--primary); }
    .program-row.selected { border-color: var(--primary); background: rgba(99, 102, 241, 0.08); }
    .program-row-top { display: flex; justify-content: space-between; gap: 0.5rem; align-items: center; }
    .program-row-meta { font-size: 0.8rem; color: var(--text-dim); margin-top: 0.25rem; }
    .status-pill { font-size: 0.7rem; text-transform: uppercase; padding: 0.15rem 0.5rem; border-radius: 999px; border: 1px solid var(--border-color); }
    .origin-pill { font-size: 0.68rem; text-transform: uppercase; padding: 0.15rem 0.5rem; border-radius: 999px; background: rgba(99, 102, 241, 0.14); color: #a5b4fc; border: 1px solid rgba(99, 102, 241, 0.3); }
    .readonly-banner { margin-top: 0.9rem; padding: 0.65rem 0.9rem; border-radius: var(--radius-md); background: rgba(245, 158, 11, 0.12); border: 1px solid rgba(245, 158, 11, 0.35); color: #fde68a; font-size: 0.84rem; display: flex; justify-content: space-between; align-items: center; gap: 0.75rem; flex-wrap: wrap; }
    .adaptation-title { display: flex; align-items: center; gap: 0.5rem; }
    .status-ACTIVE { color: #34d399; border-color: #34d399; }
    .status-PAUSED { color: #fbbf24; border-color: #fbbf24; }
    .status-COMPLETED { color: #60a5fa; border-color: #60a5fa; }
    .status-ARCHIVED { color: var(--text-dim); }
    .detail-head { display: flex; justify-content: space-between; gap: 1rem; flex-wrap: wrap; }
    .detail-meta { display: flex; flex-wrap: wrap; gap: 0.75rem; align-items: center; font-size: 0.85rem; color: var(--text-dim); margin-top: 0.4rem; }
    .detail-actions { display: flex; gap: 0.5rem; align-items: flex-start; flex-wrap: wrap; }
    .version-strip, .week-strip, .volume-strip { display: flex; flex-wrap: wrap; gap: 0.4rem; align-items: center; margin-top: 0.9rem; }
    .strip-label { font-size: 0.8rem; color: var(--text-dim); text-transform: uppercase; letter-spacing: 0.04em; }
    .chip { border: 1px solid var(--border-color); background: transparent; color: var(--text-main); border-radius: 999px; padding: 0.2rem 0.7rem; font-size: 0.8rem; cursor: pointer; }
    .chip-active { border-color: var(--primary); color: var(--primary); }
    .deload-note { font-size: 0.8rem; color: #fbbf24; margin-left: auto; }
    .volume-chip { font-size: 0.75rem; padding: 0.15rem 0.55rem; border-radius: 999px; background: rgba(99, 102, 241, 0.12); color: var(--primary); }
    .days-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 1rem; margin-top: 1rem; }
    .day-card { border: 1px solid var(--border-color); border-radius: 12px; padding: 0.9rem; background: rgba(255,255,255,0.015); }
    .day-head { display: flex; justify-content: space-between; gap: 0.5rem; align-items: flex-start; margin-bottom: 0.6rem; }
    .day-meta { font-size: 0.78rem; color: var(--text-dim); display: flex; gap: 0.5rem; flex-wrap: wrap; }
    .exercise-row { display: flex; gap: 0.7rem; padding: 0.55rem 0; border-top: 1px solid var(--border-color); }
    .ex-thumb { width: 52px; height: 52px; border-radius: 8px; object-fit: cover; flex-shrink: 0; background: #111; }
    .ex-body { flex: 1; min-width: 0; }
    .ex-title-line { display: flex; gap: 0.4rem; align-items: center; }
    .ex-tag { font-size: 0.65rem; text-transform: uppercase; color: var(--primary); border: 1px solid var(--primary); border-radius: 6px; padding: 0 0.35rem; }
    .ex-prescription { font-size: 0.78rem; color: var(--text-dim); margin-top: 0.15rem; }
    .ex-note { font-size: 0.72rem; color: var(--text-dim); opacity: 0.8; margin-top: 0.15rem; }
    .assumptions { margin-top: 1rem; font-size: 0.82rem; color: var(--text-dim); }
    .assumptions ul { margin: 0.4rem 0 0 1rem; }
    .metric-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(110px, 1fr)); gap: 0.6rem; margin-top: 0.8rem; }
    .metric { border: 1px solid var(--border-color); border-radius: 10px; padding: 0.6rem; display: flex; flex-direction: column; gap: 0.2rem; }
    .metric span { font-size: 0.72rem; color: var(--text-dim); text-transform: uppercase; }
    .metric strong { font-size: 1.05rem; }
    .reco-pill { font-size: 0.75rem; font-weight: 600; padding: 0.2rem 0.6rem; border-radius: 999px; }
    .reco-DELOAD { background: rgba(248,113,113,0.15); color: #f87171; }
    .reco-PROGRESS { background: rgba(52,211,153,0.15); color: #34d399; }
    .reco-MAINTAIN { background: rgba(96,165,250,0.15); color: #60a5fa; }
    .reasons { margin: 0.7rem 0 0 1rem; font-size: 0.83rem; color: var(--text-dim); }
    .eval-actions { display: flex; justify-content: space-between; gap: 0.75rem; align-items: center; margin-top: 0.9rem; flex-wrap: wrap; }
    .due-note { font-size: 0.82rem; color: #fbbf24; }
    .adaptation-row { display: flex; justify-content: space-between; gap: 0.75rem; padding: 0.6rem 0; border-top: 1px solid var(--border-color); font-size: 0.85rem; }
    .adaptation-row p { margin: 0.2rem 0 0; color: var(--text-dim); }
    .adaptation-date { color: var(--text-dim); font-size: 0.75rem; white-space: nowrap; }
    .empty-mini { font-size: 0.82rem; color: var(--text-dim); padding: 0.4rem 0; }
    .error-banner { color: #f87171; font-size: 0.85rem; margin-top: 0.6rem; }
    @media (max-width: 1000px) {
      .program-layout { grid-template-columns: 1fr; }
      .program-sidebar { position: static; }
    }
  `]
})
export class ProgramsComponent implements OnInit {
  private programService = inject(ProgramService);
  private router = inject(Router);

  programs = signal<ProgramSummary[]>([]);
  selected = signal<Program | null>(null);
  evaluation = signal<ProgramEvaluation | null>(null);
  adaptations = signal<ProgramAdaptation[]>([]);
  feedbackList = signal<ProgramFeedback[]>([]);
  showGenerate = signal<boolean>(false);
  editing = signal<boolean>(false);
  generating = signal<boolean>(false);
  busy = signal<boolean>(false);
  error = signal<string>('');
  selectedWeek = signal<number>(1);

  equipmentText = '';
  excludedEquipmentText = '';
  excludedMusclesText = '';

  form: ProgramRequest = {
    request: '',
    goal: '',
    experienceLevel: '',
    split: '',
    daysPerWeek: 4,
    sessionDurationMinutes: 60,
    weeks: 4
  };

  feedback: ProgramFeedback = {
    weekIndex: 1,
    dayIndex: 1,
    difficulty: 5,
    painLevel: 0,
    completionPct: 100,
    notes: ''
  };

  ngOnInit(): void {
    this.loadPrograms();
  }

  loadPrograms(): void {
    this.programService.getPrograms().subscribe({
      next: (data) => {
        this.programs.set(data);
        if (!this.selected() && data.length > 0) {
          this.selectProgram(data[0].id);
        }
      },
      error: (err) => this.error.set(err?.error?.message || 'Could not load programs')
    });
  }

  generate(): void {
    if (!this.form.request?.trim()) {
      return;
    }
    this.generating.set(true);
    this.error.set('');
    const payload: ProgramRequest = {
      ...this.form,
      equipmentAvailable: this.parseCsv(this.equipmentText),
      excludedEquipment: this.parseCsv(this.excludedEquipmentText),
      excludedMuscles: this.parseCsv(this.excludedMusclesText)
    };
    this.programService.generate(payload).subscribe({
      next: (program) => {
        this.generating.set(false);
        this.showGenerate.set(false);
        this.selectedWeek.set(1);
        this.setSelected(program);
        this.loadPrograms();
      },
      error: (err) => {
        this.generating.set(false);
        this.error.set(err?.error?.message || 'Program generation failed');
      }
    });
  }

  selectProgram(id: number): void {
    this.editing.set(false);
    this.busy.set(true);
    this.programService.getProgram(id).subscribe({
      next: (program) => {
        this.busy.set(false);
        this.selectedWeek.set(1);
        this.setSelected(program);
        this.loadFeedback(id);
        this.loadAdaptations(id);
        this.evaluation.set(null);
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(err?.error?.message || 'Could not load program');
      }
    });
  }

  selectVersion(versionNumber: number): void {
    const program = this.selected();
    if (!program?.id) {
      return;
    }
    this.programService.getVersion(program.id, versionNumber).subscribe({
      next: (version) => {
        this.selected.set({ ...program, version });
        if (versionNumber !== program.currentVersionNumber) {
          this.editing.set(false);
        }
      },
      error: (err) => this.error.set(err?.error?.message || 'Could not load version')
    });
  }

  isViewingHistorical(): boolean {
    const program = this.selected();
    if (!program?.version?.versionNumber || !program.currentVersionNumber) {
      return false;
    }
    return program.version.versionNumber !== program.currentVersionNumber;
  }

  onProgramEdited(updated: Program): void {
    this.editing.set(false);
    this.setSelected(updated);
    this.evaluation.set(null);
    this.loadPrograms();
    if (updated.id) {
      this.loadAdaptations(updated.id);
    }
  }

  reloadCurrentProgram(): void {
    const id = this.selected()?.id;
    if (id) {
      this.selectProgram(id);
    }
  }

  formatOrigin(origin?: string): string {
    switch (origin) {
      case 'USER_EDIT':
        return 'User Edit';
      case 'AI_ADAPTATION':
        return 'AI Adaptation';
      case 'AI_GENERATED':
        return 'AI Generated';
      default:
        return origin || '';
    }
  }

  shortOrigin(origin?: string): string {
    switch (origin) {
      case 'USER_EDIT':
        return 'Edit';
      case 'AI_ADAPTATION':
        return 'Adapt';
      case 'AI_GENERATED':
        return 'AI';
      default:
        return origin || '';
    }
  }

  evaluate(): void {
    const program = this.selected();
    if (!program?.id) {
      return;
    }
    this.busy.set(true);
    this.programService.getEvaluation(program.id).subscribe({
      next: (evalData) => {
        this.busy.set(false);
        this.evaluation.set(evalData);
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(err?.error?.message || 'Could not evaluate program');
      }
    });
  }

  reassess(): void {
    const program = this.selected();
    if (!program?.id) {
      return;
    }
    if (!window.confirm('Create a new program version from the current feedback?')) {
      return;
    }
    this.busy.set(true);
    this.programService.reassess(program.id).subscribe({
      next: (updated) => {
        this.busy.set(false);
        this.setSelected(updated);
        this.loadPrograms();
        this.loadAdaptations(program.id!);
        this.evaluate();
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(err?.error?.message || 'Could not reassess program');
      }
    });
  }

  toggleStatus(): void {
    const program = this.selected();
    if (!program?.id) {
      return;
    }
    const next = program.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE';
    this.busy.set(true);
    this.programService.updateStatus(program.id, next).subscribe({
      next: (updated) => {
        this.busy.set(false);
        this.setSelected(updated);
        this.loadPrograms();
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(err?.error?.message || 'Could not update status');
      }
    });
  }

  removeProgram(): void {
    const program = this.selected();
    if (!program?.id || !window.confirm('Delete this program and all its versions?')) {
      return;
    }
    this.busy.set(true);
    this.programService.deleteProgram(program.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.selected.set(null);
        this.evaluation.set(null);
        this.adaptations.set([]);
        this.feedbackList.set([]);
        this.loadPrograms();
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(err?.error?.message || 'Could not delete program');
      }
    });
  }

  sendFeedback(): void {
    const program = this.selected();
    if (!program?.id) {
      return;
    }
    this.busy.set(true);
    this.programService.submitFeedback(program.id, this.feedback).subscribe({
      next: () => {
        this.busy.set(false);
        this.loadFeedback(program.id!);
        this.feedback.notes = '';
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(err?.error?.message || 'Could not save feedback');
      }
    });
  }

  startDay(day: ProgramDay): void {
    const program = this.selected();
    if (!program?.id || !program.version) {
      return;
    }
    const draft = {
      programId: program.id,
      programVersionId: program.version.id,
      programDayId: day.id,
      weekIndex: this.selectedWeek(),
      title: `${program.title} · ${day.name} · W${this.selectedWeek()}`,
      durationMinutes: day.estimatedDurationMinutes || 60,
      exercises: day.exercises.map((exercise, index) => ({
        exerciseId: exercise.exerciseId,
        exerciseName: exercise.exerciseName,
        muscleGroup: undefined,
        equipment: undefined,
        orderIndex: index,
        sets: Array.from({ length: exercise.sets }, (_, setIndex) => ({
          setNumber: setIndex + 1,
          weightKg: 0,
          reps: exercise.repsMin,
          isWarmup: false
        }))
      }))
    };
    localStorage.setItem('gym.programDraft', JSON.stringify(draft));
    this.router.navigate(['/workouts'], { queryParams: { fromProgram: 1 } });
  }

  days(): ProgramDay[] {
    return this.selected()?.version?.days ?? [];
  }

  weeksArray(): number[] {
    return Array.from({ length: this.selected()?.weeks ?? 0 }, (_, index) => index + 1);
  }

  volumeEntries(): { key: string; value: number }[] {
    const volume = this.selected()?.version?.weeklyVolumeSets ?? {};
    return Object.keys(volume).map((key) => ({ key, value: volume[key] }));
  }

  onImageError(event: Event): void {
    (event.target as HTMLImageElement).style.display = 'none';
  }

  private loadFeedback(id: number): void {
    this.programService.getFeedback(id).subscribe({
      next: (data) => this.feedbackList.set(data),
      error: () => this.feedbackList.set([])
    });
  }

  private loadAdaptations(id: number): void {
    this.programService.getAdaptations(id).subscribe({
      next: (data) => this.adaptations.set(data),
      error: () => this.adaptations.set([])
    });
  }

  private setSelected(program: Program): void {
    this.selected.set(program);
    this.feedback = {
      ...this.feedback,
      weekIndex: this.feedback.weekIndex || 1,
      dayIndex: this.feedback.dayIndex || 1
    };
  }

  private parseCsv(value: string): string[] {
    return value
      .split(',')
      .map((item) => item.trim())
      .filter((item) => item.length > 0);
  }
}
