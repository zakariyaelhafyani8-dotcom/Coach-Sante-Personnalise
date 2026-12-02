import { Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ProgramService } from '../../services/program.service';
import { ExerciseService } from '../../services/exercise.service';
import {
  Exercise,
  Program,
  ProgramDay,
  ProgramEditDayInput,
  ProgramEditExerciseInput,
  ProgramEditIssue,
  ProgramEditPreview,
  ProgramEditRequest,
  ProgramExercise
} from '../../models/gym.models';

export interface EditorExerciseDraft {
  programExerciseId?: number;
  exerciseId?: number;
  exerciseName: string;
  imageUrl?: string;
  equipment?: string;
  primaryMuscles?: string[];
  sets: number;
  repsMin: number;
  repsMax: number;
  rir: number;
  restSeconds: number;
}

export interface EditorDayDraft {
  programDayId?: number;
  dayIndex: number;
  name: string;
  focusMuscles: string[];
  exercises: EditorExerciseDraft[];
}

@Component({
  selector: 'app-program-editor',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="card editor-card">
      <div class="editor-head">
        <div>
          <span class="editor-badge">
            <i class="fa-solid fa-pen-to-square"></i>
            Editing v{{ program.currentVersionNumber }} → v{{ program.currentVersionNumber + 1 }} (USER_EDIT)
          </span>
          <h3>Customize {{ program.title }}</h3>
          <p class="editor-sub">Add, remove, rename or reorder training days and adjust exercises or prescriptions. Historical versions stay unchanged.</p>
        </div>
        <div class="editor-head-actions">
          <button type="button" class="btn btn-secondary btn-sm" (click)="addDay()" [disabled]="days().length >= 7 || saving()">
            <i class="fa-solid fa-plus"></i> Add Day
          </button>
          <button type="button" class="btn btn-secondary btn-sm" (click)="cancelled.emit()" [disabled]="saving()">
            Cancel
          </button>
        </div>
      </div>

      <!-- Active constraints -->
      <div class="constraints-bar" *ngIf="hasConstraints()">
        <span class="bar-label">Program Constraints:</span>
        <span class="constraint-chip" *ngIf="program.constraints?.equipmentAvailable?.length">
          Available: {{ program.constraints?.equipmentAvailable?.join(', ') }}
        </span>
        <span class="constraint-chip warn" *ngIf="program.constraints?.excludedEquipment?.length">
          Excluded equip: {{ program.constraints?.excludedEquipment?.join(', ') }}
        </span>
        <span class="constraint-chip warn" *ngIf="program.constraints?.excludedMuscles?.length">
          Excluded muscles: {{ program.constraints?.excludedMuscles?.join(', ') }}
        </span>
        <span class="constraint-chip" *ngIf="program.constraints?.sessionDurationMinutes">
          Target: {{ program.constraints?.sessionDurationMinutes }} min/session
        </span>
      </div>

      <!-- Edit notes -->
      <div class="notes-row">
        <label class="form-label" for="edit-notes">Version Notes (optional)</label>
        <input id="edit-notes" class="form-control" type="text" [(ngModel)]="notes"
               (ngModelChange)="markDirty()"
               placeholder="e.g. Added Day 4 Arms & Core, swapped barbell press for dumbbell press" />
      </div>

      <!-- Days list -->
      <div class="days-editor-list">
        <div *ngFor="let day of days(); let dIdx = index" class="day-editor-card">
          <div class="day-editor-header">
            <div class="day-index-pill">Day {{ day.dayIndex }}</div>
            <input class="form-control day-name-input" type="text" [(ngModel)]="day.name"
                   (ngModelChange)="markDirty()"
                   [attr.aria-label]="'Day ' + day.dayIndex + ' name'"
                   placeholder="Day name (e.g. Upper Push)" />
            <div class="day-controls">
              <button type="button" class="btn btn-secondary btn-sm" title="Move day up"
                      (click)="moveDay(dIdx, -1)" [disabled]="dIdx === 0 || saving()">
                <i class="fa-solid fa-arrow-up"></i>
              </button>
              <button type="button" class="btn btn-secondary btn-sm" title="Move day down"
                      (click)="moveDay(dIdx, 1)" [disabled]="dIdx === days().length - 1 || saving()">
                <i class="fa-solid fa-arrow-down"></i>
              </button>
              <button type="button" class="btn btn-danger btn-sm" title="Remove day"
                      (click)="removeDay(dIdx)" [disabled]="days().length <= 1 || saving()">
                <i class="fa-solid fa-trash"></i>
              </button>
            </div>
          </div>

          <div class="day-exercises-list">
            <div *ngIf="day.exercises.length === 0" class="empty-day">
              This day has no exercises yet. Add an exercise from the catalog below.
            </div>

            <div *ngFor="let ex of day.exercises; let eIdx = index" class="ex-editor-row">
              <div class="ex-top">
                <div class="ex-identity">
                  <span class="ex-order">{{ eIdx + 1 }}</span>
                  <div>
                    <strong>{{ ex.exerciseName }}</strong>
                    <div class="ex-meta">
                      <span *ngIf="ex.equipment">{{ ex.equipment }}</span>
                      <span *ngIf="ex.primaryMuscles?.length">{{ ex.primaryMuscles?.join(', ') }}</span>
                    </div>
                  </div>
                </div>
                <div class="ex-actions">
                  <button type="button" class="btn btn-secondary btn-sm" title="Replace exercise"
                          (click)="openPicker(dIdx, eIdx)" [disabled]="saving()">
                    <i class="fa-solid fa-arrows-rotate"></i> Replace
                  </button>
                  <button type="button" class="btn btn-secondary btn-sm" title="Move up"
                          (click)="moveExercise(dIdx, eIdx, -1)" [disabled]="eIdx === 0 || saving()">
                    <i class="fa-solid fa-chevron-up"></i>
                  </button>
                  <button type="button" class="btn btn-secondary btn-sm" title="Move down"
                          (click)="moveExercise(dIdx, eIdx, 1)" [disabled]="eIdx === day.exercises.length - 1 || saving()">
                    <i class="fa-solid fa-chevron-down"></i>
                  </button>
                  <button type="button" class="btn btn-danger btn-sm" title="Remove exercise"
                          (click)="removeExercise(dIdx, eIdx)" [disabled]="saving()">
                    <i class="fa-solid fa-xmark"></i>
                  </button>
                </div>
              </div>

              <div class="rx-grid">
                <label class="rx-field">
                  <span>Sets</span>
                  <input class="form-control input-compact" type="number" min="1" max="10"
                         [(ngModel)]="ex.sets" (ngModelChange)="markDirty()" />
                </label>
                <label class="rx-field">
                  <span>Min Reps</span>
                  <input class="form-control input-compact" type="number" min="1" max="50"
                         [(ngModel)]="ex.repsMin" (ngModelChange)="markDirty()" />
                </label>
                <label class="rx-field">
                  <span>Max Reps</span>
                  <input class="form-control input-compact" type="number" min="1" max="50"
                         [(ngModel)]="ex.repsMax" (ngModelChange)="markDirty()" />
                </label>
                <label class="rx-field">
                  <span>RIR</span>
                  <input class="form-control input-compact" type="number" min="0" max="5"
                         [(ngModel)]="ex.rir" (ngModelChange)="markDirty()" />
                </label>
                <label class="rx-field">
                  <span>Rest (s)</span>
                  <input class="form-control input-compact" type="number" min="30" max="600" step="15"
                         [(ngModel)]="ex.restSeconds" (ngModelChange)="markDirty()" />
                </label>
              </div>
            </div>
          </div>

          <div class="day-footer">
            <button type="button" class="btn btn-secondary btn-sm" (click)="openPicker(dIdx)" [disabled]="saving()">
              <i class="fa-solid fa-plus"></i> Add Exercise
            </button>
          </div>
        </div>
      </div>

      <!-- Preview Panel -->
      <div class="preview-box" *ngIf="preview() as p">
        <div class="preview-header">
          <strong>
            <i class="fa-solid" [ngClass]="p.valid ? 'fa-circle-check text-primary' : 'fa-triangle-exclamation text-danger'"></i>
            {{ p.valid ? 'Validation Passed — Ready to save v' + p.proposedVersionNumber : 'Validation Errors Found' }}
          </strong>
          <span class="stale-hint" *ngIf="previewStale()">Draft changed — click Preview again</span>
        </div>

        <div class="diff-chips">
          <span class="diff-chip" *ngIf="p.diff.daysAdded">+{{ p.diff.daysAdded }} day(s)</span>
          <span class="diff-chip" *ngIf="p.diff.daysRemoved">-{{ p.diff.daysRemoved }} day(s)</span>
          <span class="diff-chip" *ngIf="p.diff.daysRenamed">{{ p.diff.daysRenamed }} renamed</span>
          <span class="diff-chip" *ngIf="p.diff.daysReordered">{{ p.diff.daysReordered }} day(s) reordered</span>
          <span class="diff-chip" *ngIf="p.diff.exercisesAdded">+{{ p.diff.exercisesAdded }} exercise(s)</span>
          <span class="diff-chip" *ngIf="p.diff.exercisesRemoved">-{{ p.diff.exercisesRemoved }} exercise(s)</span>
          <span class="diff-chip" *ngIf="p.diff.exercisesReplaced">{{ p.diff.exercisesReplaced }} replaced</span>
          <span class="diff-chip" *ngIf="p.diff.exercisesReordered">{{ p.diff.exercisesReordered }} reordered</span>
          <span class="diff-chip" *ngIf="p.diff.prescriptionChanges">{{ p.diff.prescriptionChanges }} prescription edit(s)</span>
        </div>

        <div class="volume-preview" *ngIf="previewVolumeEntries().length">
          <span class="bar-label">Recalculated Weekly Sets:</span>
          <span *ngFor="let item of previewVolumeEntries()" class="vol-pill">{{ item.key }}: {{ item.value }}</span>
        </div>

        <div class="issues-list errors" *ngIf="p.errors.length">
          <div *ngFor="let issue of p.errors" class="issue-row error">
            <strong>{{ issue.code }}</strong>: {{ issue.message }}
          </div>
        </div>

        <div class="issues-list warnings" *ngIf="p.warnings.length">
          <div *ngFor="let issue of p.warnings" class="issue-row warning">
            <strong>{{ issue.code }}</strong>: {{ issue.message }}
          </div>
        </div>
      </div>

      <!-- Save errors & conflict -->
      <div class="issues-list errors" *ngIf="validationErrors().length">
        <div *ngFor="let issue of validationErrors()" class="issue-row error">
          <strong>{{ issue.code }}</strong>: {{ issue.message }}
        </div>
      </div>

      <div class="conflict-banner" *ngIf="errorMessage()">
        <span><i class="fa-solid fa-circle-exclamation"></i> {{ errorMessage() }}</span>
        <button *ngIf="conflictDetected()" type="button" class="btn btn-secondary btn-sm" (click)="reloadRequested.emit()">
          Reload Latest Version
        </button>
      </div>

      <!-- Footer Actions -->
      <div class="editor-footer">
        <button type="button" class="btn btn-secondary" (click)="runPreview()" [disabled]="previewing() || saving()">
          <i class="fa-solid" [ngClass]="previewing() ? 'fa-spinner fa-spin' : 'fa-magnifying-glass-chart'"></i>
          {{ previewing() ? 'Validating…' : 'Preview & Validate' }}
        </button>
        <button type="button" class="btn btn-primary" (click)="saveChanges()" [disabled]="saving() || previewing()">
          <i class="fa-solid" [ngClass]="saving() ? 'fa-spinner fa-spin' : 'fa-floppy-disk'"></i>
          {{ saving() ? 'Saving Version…' : 'Save as v' + (program.currentVersionNumber + 1) }}
        </button>
      </div>

      <!-- Catalog Picker Modal -->
      <div class="modal-overlay" *ngIf="pickerTarget() !== null">
        <div class="modal-content">
          <div class="modal-header">
            <h3>
              <i class="fa-solid fa-dumbbell text-primary"></i>
              {{ pickerTarget()?.exIdx !== undefined ? 'Replace Exercise' : 'Add Exercise from Catalog' }}
            </h3>
            <button type="button" class="btn btn-icon btn-secondary" (click)="closePicker()">
              <i class="fa-solid fa-xmark"></i>
            </button>
          </div>
          <div class="modal-body">
            <div class="picker-filters">
              <input class="form-control" type="text" [(ngModel)]="pickerSearch" placeholder="Search exercise by name or equipment…" />
              <select class="form-control" [(ngModel)]="pickerMuscle">
                <option value="ALL">All Muscle Groups</option>
                <option value="CHEST">Chest</option>
                <option value="BACK">Back</option>
                <option value="LEGS">Legs</option>
                <option value="SHOULDERS">Shoulders</option>
                <option value="BICEPS">Biceps</option>
                <option value="TRICEPS">Triceps</option>
                <option value="CORE">Core</option>
                <option value="CALVES">Calves</option>
                <option value="FULL_BODY">Full Body</option>
              </select>
            </div>
            <div class="picker-list">
              <div *ngIf="filteredCatalog().length === 0" class="empty-day">
                No catalog exercises match your filter.
              </div>
              <button *ngFor="let cat of filteredCatalog()" type="button" class="picker-item" (click)="pickExercise(cat)">
                <div>
                  <strong>{{ cat.name }}</strong>
                  <div class="ex-meta">{{ cat.muscleGroup }} · {{ cat.equipment }} <span *ngIf="cat.level">· {{ cat.level }}</span></div>
                </div>
                <span class="badge badge-LEGS">Select</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .editor-card { border-color: rgba(16, 185, 129, 0.35); margin-top: 1.25rem; }
    .editor-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; flex-wrap: wrap; margin-bottom: 1rem; }
    .editor-badge { display: inline-flex; align-items: center; gap: 0.4rem; font-size: 0.72rem; font-weight: 700; text-transform: uppercase; letter-spacing: 0.06em; color: var(--primary); background: rgba(16, 185, 129, 0.12); border: 1px solid rgba(16, 185, 129, 0.3); padding: 0.2rem 0.6rem; border-radius: 999px; margin-bottom: 0.4rem; }
    .editor-head h3 { color: #fff; font-size: 1.2rem; }
    .editor-sub { color: var(--text-muted); font-size: 0.85rem; margin-top: 0.2rem; }
    .editor-head-actions { display: flex; gap: 0.5rem; }
    .constraints-bar { display: flex; flex-wrap: wrap; gap: 0.45rem; align-items: center; padding: 0.65rem 0.85rem; background: rgba(255, 255, 255, 0.02); border: 1px solid var(--border-color); border-radius: var(--radius-md); margin-bottom: 1rem; }
    .bar-label { font-size: 0.75rem; font-weight: 700; text-transform: uppercase; color: var(--text-dim); }
    .constraint-chip { font-size: 0.75rem; padding: 0.15rem 0.55rem; border-radius: 999px; background: rgba(99, 102, 241, 0.14); color: #a5b4fc; border: 1px solid rgba(99, 102, 241, 0.3); }
    .constraint-chip.warn { background: rgba(245, 158, 11, 0.14); color: #fbbf24; border-color: rgba(245, 158, 11, 0.3); }
    .notes-row { margin-bottom: 1.15rem; display: flex; flex-direction: column; gap: 0.35rem; }
    .days-editor-list { display: flex; flex-direction: column; gap: 1rem; }
    .day-editor-card { background: rgba(255, 255, 255, 0.02); border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 1rem; }
    .day-editor-header { display: flex; align-items: center; gap: 0.65rem; flex-wrap: wrap; margin-bottom: 0.85rem; }
    .day-index-pill { font-family: var(--font-heading); font-weight: 800; font-size: 0.8rem; color: var(--primary); background: rgba(16, 185, 129, 0.12); border: 1px solid rgba(16, 185, 129, 0.25); padding: 0.35rem 0.7rem; border-radius: 999px; white-space: nowrap; }
    .day-name-input { flex: 1; min-width: 180px; padding: 0.5rem 0.75rem; }
    .day-controls { display: flex; gap: 0.35rem; }
    .day-exercises-list { display: flex; flex-direction: column; gap: 0.65rem; }
    .empty-day { padding: 1rem; text-align: center; color: var(--text-dim); font-size: 0.85rem; border: 1px dashed var(--border-color); border-radius: var(--radius-sm); }
    .ex-editor-row { background: var(--bg-dark); border: 1px solid var(--border-color); border-radius: var(--radius-sm); padding: 0.75rem; }
    .ex-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 0.75rem; flex-wrap: wrap; margin-bottom: 0.65rem; }
    .ex-identity { display: flex; align-items: center; gap: 0.6rem; }
    .ex-order { width: 24px; height: 24px; border-radius: 50%; background: rgba(99, 102, 241, 0.2); color: #a5b4fc; display: flex; align-items: center; justify-content: center; font-size: 0.75rem; font-weight: 700; flex-shrink: 0; }
    .ex-identity strong { color: #fff; font-size: 0.92rem; }
    .ex-meta { font-size: 0.75rem; color: var(--text-dim); display: flex; gap: 0.45rem; flex-wrap: wrap; }
    .ex-actions { display: flex; gap: 0.3rem; flex-wrap: wrap; }
    .rx-grid { display: grid; grid-template-columns: repeat(5, minmax(75px, 1fr)); gap: 0.5rem; }
    .rx-field { display: flex; flex-direction: column; gap: 0.25rem; }
    .rx-field span { font-size: 0.68rem; font-weight: 700; text-transform: uppercase; color: var(--text-dim); }
    .input-compact { padding: 0.4rem 0.55rem; font-size: 0.85rem; }
    .day-footer { margin-top: 0.75rem; padding-top: 0.65rem; border-top: 1px solid var(--border-color); }
    .preview-box { margin-top: 1.15rem; padding: 1rem; border-radius: var(--radius-md); background: rgba(255, 255, 255, 0.03); border: 1px solid var(--border-color); display: flex; flex-direction: column; gap: 0.75rem; }
    .preview-header { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem; }
    .stale-hint { font-size: 0.75rem; color: var(--accent-amber); }
    .diff-chips, .volume-preview { display: flex; flex-wrap: wrap; gap: 0.4rem; align-items: center; }
    .diff-chip { font-size: 0.75rem; padding: 0.2rem 0.55rem; border-radius: 999px; background: rgba(99, 102, 241, 0.14); color: #c7d2fe; }
    .vol-pill { font-size: 0.75rem; padding: 0.2rem 0.55rem; border-radius: 999px; background: rgba(16, 185, 129, 0.14); color: #34d399; }
    .issues-list { display: flex; flex-direction: column; gap: 0.4rem; margin-top: 0.5rem; }
    .issue-row { padding: 0.55rem 0.8rem; border-radius: var(--radius-sm); font-size: 0.82rem; }
    .issue-row.error { background: rgba(239, 68, 68, 0.14); border: 1px solid rgba(239, 68, 68, 0.35); color: #fca5a5; }
    .issue-row.warning { background: rgba(245, 158, 11, 0.12); border: 1px solid rgba(245, 158, 11, 0.35); color: #fde68a; }
    .conflict-banner { margin-top: 1rem; padding: 0.75rem 1rem; border-radius: var(--radius-md); background: rgba(239, 68, 68, 0.15); border: 1px solid rgba(239, 68, 68, 0.4); color: #fca5a5; display: flex; justify-content: space-between; align-items: center; gap: 0.75rem; flex-wrap: wrap; font-size: 0.85rem; }
    .editor-footer { margin-top: 1.25rem; padding-top: 1rem; border-top: 1px solid var(--border-color); display: flex; justify-content: flex-end; gap: 0.75rem; flex-wrap: wrap; }
    .picker-filters { display: grid; grid-template-columns: 1fr 180px; gap: 0.6rem; margin-bottom: 1rem; }
    .picker-list { max-height: 360px; overflow-y: auto; display: flex; flex-direction: column; gap: 0.45rem; }
    .picker-item { width: 100%; text-align: left; display: flex; justify-content: space-between; align-items: center; gap: 0.75rem; padding: 0.7rem 0.85rem; background: var(--bg-input); border: 1px solid var(--border-color); border-radius: var(--radius-sm); color: var(--text-main); cursor: pointer; transition: border-color 0.15s; }
    .picker-item:hover { border-color: var(--primary); }
    .text-primary { color: var(--primary); }
    .text-danger { color: var(--danger); }
    @media (max-width: 720px) {
      .rx-grid { grid-template-columns: repeat(2, 1fr); }
      .picker-filters { grid-template-columns: 1fr; }
    }
  `]
})
export class ProgramEditorComponent implements OnInit, OnChanges {
  @Input({ required: true }) program!: Program;
  @Output() saved = new EventEmitter<Program>();
  @Output() cancelled = new EventEmitter<void>();
  @Output() reloadRequested = new EventEmitter<void>();

  private programService = inject(ProgramService);
  private exerciseService = inject(ExerciseService);

  days = signal<EditorDayDraft[]>([]);
  catalog = signal<Exercise[]>([]);
  notes = '';

  preview = signal<ProgramEditPreview | null>(null);
  previewStale = signal(false);
  previewing = signal(false);
  saving = signal(false);
  errorMessage = signal('');
  conflictDetected = signal(false);
  validationErrors = signal<ProgramEditIssue[]>([]);

  pickerTarget = signal<{ dayIdx: number; exIdx?: number } | null>(null);
  pickerSearch = '';
  pickerMuscle = 'ALL';

  ngOnInit(): void {
    this.initFromProgram();
    this.exerciseService.getExercises().subscribe({
      next: (items) => this.catalog.set(items),
      error: () => this.catalog.set([])
    });
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['program'] && !changes['program'].firstChange) {
      this.initFromProgram();
    }
  }

  initFromProgram(): void {
    const versionDays = this.program?.version?.days ?? [];
    const cloned: EditorDayDraft[] = versionDays.map((day: ProgramDay, idx: number) => ({
      programDayId: day.id,
      dayIndex: idx + 1,
      name: day.name,
      focusMuscles: [...(day.focusMuscles ?? [])],
      exercises: (day.exercises ?? []).map((ex: ProgramExercise) => ({
        programExerciseId: ex.id,
        exerciseId: ex.exerciseId,
        exerciseName: ex.exerciseName,
        imageUrl: ex.imageUrl,
        equipment: ex.equipment,
        primaryMuscles: [...(ex.primaryMuscles ?? [])],
        sets: ex.sets,
        repsMin: ex.repsMin,
        repsMax: ex.repsMax,
        rir: ex.rir ?? 2,
        restSeconds: ex.restSeconds
      }))
    }));
    this.days.set(cloned);
    this.notes = '';
    this.preview.set(null);
    this.previewStale.set(false);
    this.errorMessage.set('');
    this.conflictDetected.set(false);
    this.validationErrors.set([]);
  }

  hasConstraints(): boolean {
    const c = this.program?.constraints;
    return !!(c && (c.equipmentAvailable?.length || c.excludedEquipment?.length || c.excludedMuscles?.length || c.sessionDurationMinutes));
  }

  markDirty(): void {
    if (this.preview()) {
      this.previewStale.set(true);
    }
    this.validationErrors.set([]);
    this.errorMessage.set('');
  }

  addDay(): void {
    if (this.days().length >= 7) return;
    this.days.update(list => {
      const nextIndex = list.length + 1;
      return [
        ...list,
        {
          dayIndex: nextIndex,
          name: `Day ${nextIndex} - Custom`,
          focusMuscles: [],
          exercises: []
        }
      ];
    });
    this.markDirty();
  }

  removeDay(index: number): void {
    if (this.days().length <= 1) return;
    this.days.update(list => this.reindexDays(list.filter((_, idx) => idx !== index)));
    this.markDirty();
  }

  moveDay(index: number, delta: -1 | 1): void {
    const target = index + delta;
    const current = [...this.days()];
    if (target < 0 || target >= current.length) return;
    [current[index], current[target]] = [current[target], current[index]];
    this.days.set(this.reindexDays(current));
    this.markDirty();
  }

  moveExercise(dayIdx: number, exIdx: number, delta: -1 | 1): void {
    this.days.update(list =>
      list.map((day, i) => {
        if (i !== dayIdx) return day;
        const target = exIdx + delta;
        if (target < 0 || target >= day.exercises.length) return day;
        const nextEx = [...day.exercises];
        [nextEx[exIdx], nextEx[target]] = [nextEx[target], nextEx[exIdx]];
        return { ...day, exercises: nextEx };
      })
    );
    this.markDirty();
  }

  removeExercise(dayIdx: number, exIdx: number): void {
    this.days.update(list =>
      list.map((day, i) =>
        i === dayIdx
          ? { ...day, exercises: day.exercises.filter((_, j) => j !== exIdx) }
          : day
      )
    );
    this.markDirty();
  }

  openPicker(dayIdx: number, exIdx?: number): void {
    this.pickerSearch = '';
    this.pickerMuscle = 'ALL';
    this.pickerTarget.set({ dayIdx, exIdx });
  }

  closePicker(): void {
    this.pickerTarget.set(null);
  }

  filteredCatalog(): Exercise[] {
    const query = this.pickerSearch.trim().toLowerCase();
    const muscle = this.pickerMuscle;
    return this.catalog().filter(item => {
      if (muscle !== 'ALL' && item.muscleGroup !== muscle) return false;
      if (!query) return true;
      return item.name.toLowerCase().includes(query)
        || item.equipment.toLowerCase().includes(query)
        || item.muscleGroup.toLowerCase().includes(query);
    });
  }

  pickExercise(selectedEx: Exercise): void {
    const target = this.pickerTarget();
    if (!target) return;

    this.days.update(list =>
      list.map((day, i) => {
        if (i !== target.dayIdx) return day;
        const nextExercises = [...day.exercises];
        if (target.exIdx !== undefined) {
          const prev = nextExercises[target.exIdx];
          nextExercises[target.exIdx] = {
            ...prev,
            exerciseId: selectedEx.id,
            exerciseName: selectedEx.name,
            imageUrl: selectedEx.imageUrl,
            equipment: selectedEx.equipment,
            primaryMuscles: [selectedEx.muscleGroup]
          };
        } else {
          nextExercises.push({
            exerciseId: selectedEx.id,
            exerciseName: selectedEx.name,
            imageUrl: selectedEx.imageUrl,
            equipment: selectedEx.equipment,
            primaryMuscles: [selectedEx.muscleGroup],
            sets: 3,
            repsMin: 8,
            repsMax: 12,
            rir: 2,
            restSeconds: 90
          });
        }
        return { ...day, exercises: nextExercises };
      })
    );
    this.closePicker();
    this.markDirty();
  }

  buildRequest(): ProgramEditRequest {
    const daysPayload: ProgramEditDayInput[] = this.days().map((day, idx) => ({
      programDayId: day.programDayId,
      dayIndex: idx + 1,
      name: day.name.trim(),
      focusMuscles: day.focusMuscles ?? [],
      exercises: day.exercises.map((ex): ProgramEditExerciseInput => ({
        programExerciseId: ex.programExerciseId,
        exerciseId: Number(ex.exerciseId),
        sets: Number(ex.sets),
        repsMin: Number(ex.repsMin),
        repsMax: Number(ex.repsMax),
        rir: Number(ex.rir),
        restSeconds: Number(ex.restSeconds)
      }))
    }));

    return {
      baseVersionNumber: this.program.currentVersionNumber,
      notes: this.notes.trim() || undefined,
      days: daysPayload
    };
  }

  runPreview(): void {
    if (!this.program?.id) return;
    this.previewing.set(true);
    this.errorMessage.set('');
    this.conflictDetected.set(false);
    this.validationErrors.set([]);

    this.programService.previewEdit(this.program.id, this.buildRequest()).subscribe({
      next: (result) => {
        this.previewing.set(false);
        this.preview.set(result);
        this.previewStale.set(false);
      },
      error: (err) => {
        this.previewing.set(false);
        this.handleError(err, 'Preview failed');
      }
    });
  }

  saveChanges(): void {
    if (!this.program?.id) return;
    this.saving.set(true);
    this.errorMessage.set('');
    this.conflictDetected.set(false);
    this.validationErrors.set([]);

    this.programService.saveEdit(this.program.id, this.buildRequest()).subscribe({
      next: (updated) => {
        this.saving.set(false);
        this.saved.emit(updated);
      },
      error: (err) => {
        this.saving.set(false);
        this.handleError(err, 'Could not save program edits');
      }
    });
  }

  previewVolumeEntries(): { key: string; value: number }[] {
    const vol = this.preview()?.weeklyVolumeSets ?? {};
    return Object.keys(vol).map(key => ({ key, value: vol[key] }));
  }

  private reindexDays(list: EditorDayDraft[]): EditorDayDraft[] {
    return list.map((day, idx) => ({ ...day, dayIndex: idx + 1 }));
  }

  private handleError(err: any, fallback: string): void {
    if (err?.status === 409) {
      this.conflictDetected.set(true);
      this.errorMessage.set(err?.error?.message || 'Program changed while editing. Reload the latest version.');
      return;
    }
    if (Array.isArray(err?.error?.details)) {
      this.validationErrors.set(err.error.details);
    }
    this.errorMessage.set(err?.error?.message || fallback);
  }
}
