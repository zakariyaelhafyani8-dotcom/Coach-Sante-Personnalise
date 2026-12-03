import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { WorkoutService } from '../../services/workout.service';
import { ExerciseService } from '../../services/exercise.service';
import { Exercise, WorkoutExercise, WorkoutSession } from '../../models/gym.models';

@Component({
  selector: 'app-workouts',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <!-- Header -->
      <div class="header-section">
        <div>
          <h1 class="page-title">Workout History & Logger</h1>
          <p class="page-subtitle">Record your sets, weights, and reps to monitor progressive growth</p>
        </div>
        <button class="btn btn-primary" (click)="openLogModal()">
          <i class="fa-solid fa-plus"></i>
          <span>Log New Workout</span>
        </button>
      </div>

      <!-- Workouts List -->
      <div class="workouts-list">
        <div *ngFor="let session of workouts()" class="card session-card">
          <!-- Session Header -->
          <div class="session-top">
            <div class="session-title-group">
              <div class="date-badge">
                <span class="day">{{ getDayNumber(session.sessionDate) }}</span>
                <span class="month">{{ getMonthShort(session.sessionDate) }}</span>
              </div>
              <div>
                <h3 class="session-title">{{ session.title }}</h3>
                <div class="session-meta">
                  <span *ngIf="session.durationMinutes"><i class="fa-solid fa-clock"></i> {{ session.durationMinutes }} mins</span>
                  <span><i class="fa-solid fa-layer-group"></i> {{ session.totalSets }} sets</span>
                  <span><i class="fa-solid fa-dumbbell"></i> {{ metric(session.totalVolumeKg) }} kg volume</span>
                </div>
              </div>
            </div>

            <div class="session-actions">
              <button class="btn btn-danger btn-sm" (click)="deleteWorkout(session.id!)" title="Delete Session">
                <i class="fa-solid fa-trash"></i>
              </button>
            </div>
          </div>

          <!-- Notes -->
          <p *ngIf="session.notes" class="session-notes">
            <i class="fa-solid fa-comment-dots"></i> {{ session.notes }}
          </p>

          <!-- Exercises & Sets Breakdown -->
          <div class="session-exercises">
            <div *ngFor="let we of session.exercises" class="session-exercise-item">
              <div class="exercise-name-row">
                <span class="we-name">{{ we.exerciseName }}</span>
                <span class="badge" [ngClass]="'badge-' + we.muscleGroup">{{ we.muscleGroup }}</span>
              </div>

              <!-- Sets Table -->
              <div class="sets-table-wrap">
                <table class="sets-table">
                  <thead>
                    <tr>
                      <th>Set</th>
                      <th>Weight</th>
                      <th>Reps</th>
                      <th>Volume</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr *ngFor="let set of we.sets" [class.warmup-row]="set.isWarmup">
                      <td>
                        <span class="set-num-badge">
                          {{ set.setNumber }}
                          <small *ngIf="set.isWarmup">(W)</small>
                        </span>
                      </td>
                      <td class="bold-weight">{{ set.weightKg }} kg</td>
                      <td class="bold-reps">{{ set.reps }} reps</td>
                      <td class="set-volume">{{ formatNumber(set.weightKg * set.reps) }} kg</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </div>

        <!-- Empty State -->
        <div *ngIf="workouts().length === 0" class="card empty-state">
          <i class="fa-solid fa-calendar-xmark empty-icon"></i>
          <h3>No workouts logged yet</h3>
          <p>Start your training journey by logging your first workout session.</p>
          <button class="btn btn-primary" (click)="openLogModal()" style="margin-top: 1rem;">
            Log Your First Workout
          </button>
        </div>
      </div>

      <!-- Log Workout Modal -->
      <div class="modal-overlay" *ngIf="showModal()">
        <div class="modal-content modal-large">
          <div class="modal-header">
            <h3><i class="fa-solid fa-dumbbell text-primary"></i> Log Training Session</h3>
            <button class="btn btn-icon btn-secondary" (click)="closeModal()">
              <i class="fa-solid fa-xmark"></i>
            </button>
          </div>

          <form (ngSubmit)="saveWorkout()">
            <div class="modal-body">
              <!-- Basic Info -->
              <div class="grid grid-cols-3 gap-3">
                <div class="form-group col-span-2">
                  <label class="form-label">Workout Title</label>
                  <input type="text" class="form-control" [(ngModel)]="newSession.title" name="title" placeholder="e.g. Push Day Heavy, Leg Hypertrophy" required />
                </div>
                <div class="form-group">
                  <label class="form-label">Date</label>
                  <input type="date" class="form-control" [(ngModel)]="newSession.sessionDate" name="sessionDate" required />
                </div>
              </div>

              <div class="grid grid-cols-2 gap-3">
                <div class="form-group">
                  <label class="form-label">Duration (minutes)</label>
                  <input type="number" class="form-control" [(ngModel)]="newSession.durationMinutes" name="durationMinutes" placeholder="60" />
                </div>
                <div class="form-group">
                  <label class="form-label">Session Notes</label>
                  <input type="text" class="form-control" [(ngModel)]="newSession.notes" name="notes" placeholder="e.g. Felt great energy, broke bench PR!" />
                </div>
              </div>

              <!-- Exercise Selection Bar -->
              <div class="add-exercise-bar">
                <label class="form-label">Add Exercise to Session:</label>
                <div class="flex gap-2">
                  <select class="form-control flex-1" [(ngModel)]="selectedExerciseIdToAdd" name="exerciseSelect">
                    <option [ngValue]="null">Select an exercise from library...</option>
                    <option *ngFor="let ex of allExercises()" [ngValue]="ex.id">
                      {{ ex.name }} ({{ ex.muscleGroup }} - {{ ex.equipment }})
                    </option>
                  </select>
                  <button type="button" class="btn btn-secondary" (click)="addExerciseToSession()" [disabled]="!selectedExerciseIdToAdd">
                    <i class="fa-solid fa-plus"></i> Add
                  </button>
                </div>
              </div>

              <!-- Added Exercises & Sets -->
              <div class="added-exercises-list">
                <div *ngFor="let we of newSession.exercises; let eIdx = index" class="exercise-block">
                  <div class="ex-block-header">
                    <div class="flex items-center gap-2">
                      <span class="ex-index">{{ eIdx + 1 }}</span>
                      <h4>{{ we.exerciseName }}</h4>
                      <span class="badge" [ngClass]="'badge-' + we.muscleGroup">{{ we.muscleGroup }}</span>
                    </div>
                    <button type="button" class="btn btn-danger btn-sm" (click)="removeExercise(eIdx)">
                      <i class="fa-solid fa-trash"></i>
                    </button>
                  </div>

                  <!-- Sets List -->
                  <div class="sets-editor">
                    <div class="sets-header-row">
                      <span>Set</span>
                      <span>Weight (kg)</span>
                      <span>Reps</span>
                      <span>Warmup?</span>
                      <span>Action</span>
                    </div>

                    <div *ngFor="let s of we.sets; let sIdx = index" class="set-row">
                      <span class="set-badge">{{ s.setNumber }}</span>
                      <input type="number" step="0.5" class="form-control input-sm" [(ngModel)]="s.weightKg" [name]="'w_' + eIdx + '_' + sIdx" placeholder="kg" required />
                      <input type="number" class="form-control input-sm" [(ngModel)]="s.reps" [name]="'r_' + eIdx + '_' + sIdx" placeholder="reps" required />
                      <div class="flex justify-center items-center">
                        <input type="checkbox" [(ngModel)]="s.isWarmup" [name]="'warm_' + eIdx + '_' + sIdx" />
                      </div>
                      <button type="button" class="btn-remove-set" (click)="removeSet(we, sIdx)">
                        <i class="fa-solid fa-xmark"></i>
                      </button>
                    </div>

                    <button type="button" class="btn-add-set" (click)="addSet(we)">
                      <i class="fa-solid fa-plus"></i> Add Set
                    </button>
                  </div>
                </div>
              </div>

              <!-- Live Total Calculation Preview -->
              <div class="live-calc-box" *ngIf="newSession.exercises.length > 0">
                <div class="calc-item">
                  <span class="calc-label">Total Exercises:</span>
                  <span class="calc-val">{{ newSession.exercises.length }}</span>
                </div>
                <div class="calc-item">
                  <span class="calc-label">Working Sets:</span>
                  <span class="calc-val">{{ calculateLiveSets() }}</span>
                </div>
                <div class="calc-item">
                  <span class="calc-label">Total Reps:</span>
                  <span class="calc-val">{{ calculateLiveReps() }}</span>
                </div>
                <div class="calc-item highlight">
                  <span class="calc-label">Calculated Volume:</span>
                  <span class="calc-val">{{ formatNumber(calculateLiveVolume()) }} kg</span>
                </div>
              </div>
            </div>

            <div class="modal-footer">
              <button type="button" class="btn btn-secondary" (click)="closeModal()">Cancel</button>
              <button type="submit" class="btn btn-primary" [disabled]="newSession.exercises.length === 0 || !newSession.title">
                Save & Record Growth
              </button>
            </div>
          </form>
        </div>
      </div>

    </div>
  `,
  styles: [`
    .header-section {
      display: flex;
      align-items: center;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 1rem;
      margin-bottom: 2rem;
    }
    .page-title {
      font-size: 2rem;
      color: #fff;
    }
    .page-subtitle {
      color: var(--text-muted);
      font-size: 0.95rem;
    }
    .workouts-list {
      display: flex;
      flex-direction: column;
      gap: 1.5rem;
    }
    .session-card {
      padding: 1.5rem;
    }
    .session-top {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 1rem;
      border-bottom: 1px solid var(--border-color);
      padding-bottom: 1rem;
    }
    .session-title-group {
      display: flex;
      align-items: center;
      gap: 1rem;
    }
    .date-badge {
      width: 50px;
      height: 50px;
      background: rgba(56, 189, 248, 0.12);
      border: 1px solid rgba(56, 189, 248, 0.3);
      border-radius: var(--radius-md);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      line-height: 1;
    }
    .date-badge .day {
      font-family: var(--font-heading);
      font-size: 1.25rem;
      font-weight: 800;
      color: #38bdf8;
    }
    .date-badge .month {
      font-size: 0.65rem;
      text-transform: uppercase;
      font-weight: 700;
      color: var(--text-muted);
    }
    .session-title {
      font-size: 1.25rem;
      color: #fff;
    }
    .session-meta {
      display: flex;
      gap: 1rem;
      font-size: 0.825rem;
      color: var(--text-muted);
      margin-top: 0.2rem;
    }
    .session-notes {
      font-size: 0.85rem;
      color: var(--text-dim);
      font-style: italic;
      margin-bottom: 1.25rem;
      background: rgba(255, 255, 255, 0.02);
      padding: 0.6rem 0.9rem;
      border-radius: var(--radius-sm);
    }
    .session-exercises {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
      gap: 1rem;
    }
    .session-exercise-item {
      background: rgba(255, 255, 255, 0.02);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      padding: 1rem;
    }
    .exercise-name-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.75rem;
    }
    .we-name {
      font-weight: 700;
      color: #fff;
      font-size: 0.95rem;
    }
    .sets-table-wrap {
      overflow-x: auto;
    }
    .sets-table {
      width: 100%;
      border-collapse: collapse;
      font-size: 0.825rem;
    }
    .sets-table th {
      text-align: left;
      padding: 0.35rem 0.5rem;
      color: var(--text-dim);
      font-weight: 600;
      border-bottom: 1px solid var(--border-color);
    }
    .sets-table td {
      padding: 0.45rem 0.5rem;
      border-bottom: 1px solid rgba(255, 255, 255, 0.03);
    }
    .set-num-badge {
      font-weight: 700;
      color: var(--text-muted);
    }
    .bold-weight {
      font-weight: 700;
      color: #38bdf8;
    }
    .bold-reps {
      font-weight: 700;
      color: #38bdf8;
    }
    .set-volume {
      color: var(--text-dim);
    }
    .warmup-row {
      opacity: 0.6;
    }
    .modal-large {
      max-width: 750px;
    }
    .add-exercise-bar {
      margin: 1.25rem 0;
      padding: 1rem;
      background: rgba(255, 255, 255, 0.02);
      border: 1px dashed var(--border-color);
      border-radius: var(--radius-md);
    }
    .added-exercises-list {
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
      margin-bottom: 1.5rem;
    }
    .exercise-block {
      background: rgba(255, 255, 255, 0.03);
      border: 1px solid var(--border-color);
      border-radius: var(--radius-md);
      padding: 1.25rem;
    }
    .ex-block-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 1rem;
    }
    .ex-index {
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: var(--primary);
      color: #03202e;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 0.75rem;
      font-weight: 700;
    }
    .sets-header-row {
      display: grid;
      grid-template-columns: 40px 1fr 1fr 70px 40px;
      gap: 0.5rem;
      font-size: 0.75rem;
      font-weight: 700;
      color: var(--text-dim);
      text-transform: uppercase;
      margin-bottom: 0.4rem;
      align-items: center;
      text-align: center;
    }
    .set-row {
      display: grid;
      grid-template-columns: 40px 1fr 1fr 70px 40px;
      gap: 0.5rem;
      align-items: center;
      margin-bottom: 0.5rem;
    }
    .set-badge {
      font-weight: 700;
      color: var(--text-muted);
      text-align: center;
    }
    .input-sm {
      padding: 0.45rem 0.65rem;
      font-size: 0.85rem;
      text-align: center;
    }
    .btn-remove-set {
      background: none;
      border: none;
      color: var(--danger);
      cursor: pointer;
      font-size: 1rem;
    }
    .btn-add-set {
      margin-top: 0.5rem;
      background: transparent;
      border: 1px dashed var(--border-color);
      color: var(--primary);
      padding: 0.4rem 0.8rem;
      border-radius: var(--radius-sm);
      font-size: 0.8rem;
      font-weight: 600;
      cursor: pointer;
      display: inline-flex;
      align-items: center;
      gap: 0.4rem;
    }
    .btn-add-set:hover {
      background: rgba(56, 189, 248, 0.1);
      border-color: var(--primary);
    }
    .live-calc-box {
      display: flex;
      justify-content: space-around;
      background: rgba(56, 189, 248, 0.08);
      border: 1px solid rgba(56, 189, 248, 0.25);
      border-radius: var(--radius-md);
      padding: 0.9rem;
      margin-top: 1rem;
    }
    .calc-item {
      display: flex;
      flex-direction: column;
      align-items: center;
    }
    .calc-label {
      font-size: 0.75rem;
      color: var(--text-muted);
    }
    .calc-val {
      font-family: var(--font-heading);
      font-weight: 700;
      font-size: 1.15rem;
      color: #fff;
    }
    .calc-item.highlight .calc-val {
      color: #38bdf8;
    }
    .empty-state {
      text-align: center;
      padding: 4rem 2rem;
    }
    .empty-icon {
      font-size: 3rem;
      color: var(--text-dim);
      margin-bottom: 1rem;
    }
  `]
})
export class WorkoutsComponent implements OnInit {
  private workoutService = inject(WorkoutService);
  private exerciseService = inject(ExerciseService);
  private route = inject(ActivatedRoute);

  workouts = signal<WorkoutSession[]>([]);
  allExercises = signal<Exercise[]>([]);
  showModal = signal<boolean>(false);

  selectedExerciseIdToAdd: number | null = null;

  newSession: WorkoutSession = {
    sessionDate: new Date().toISOString().substring(0, 10),
    title: '',
    durationMinutes: 60,
    notes: '',
    exercises: []
  };

  ngOnInit(): void {
    this.loadWorkouts();
    this.loadExercises();

    this.route.queryParams.subscribe(params => {
      if (params['fromProgram']) {
        this.loadProgramDraft();
      }
      if (params['addExerciseId']) {
        const exId = Number(params['addExerciseId']);
        this.openLogModal();
        this.selectedExerciseIdToAdd = exId;
        setTimeout(() => this.addExerciseToSession(), 100);
      }
    });
  }

  loadProgramDraft(): void {
    const raw = localStorage.getItem('gym.programDraft');
    if (!raw) {
      return;
    }
    localStorage.removeItem('gym.programDraft');
    try {
      const draft = JSON.parse(raw);
      const exercises = (draft.exercises || []).filter((we: WorkoutExercise) => !!we.exerciseId);
      if (exercises.length === 0) {
        return;
      }
      this.newSession = {
        sessionDate: new Date().toISOString().substring(0, 10),
        title: draft.title || 'Program Session',
        durationMinutes: draft.durationMinutes || 60,
        notes: '',
        programVersionId: draft.programVersionId,
        programDayId: draft.programDayId,
        weekIndex: draft.weekIndex,
        exercises
      };
      this.showModal.set(true);
    } catch (err) {
      console.error('Could not restore program draft', err);
    }
  }

  loadWorkouts(): void {
    this.workoutService.getWorkouts().subscribe({
      next: (data) => this.workouts.set(data),
      error: (err) => console.error('Failed to load workouts', err)
    });
  }

  loadExercises(): void {
    this.exerciseService.getExercises().subscribe({
      next: (data) => this.allExercises.set(data),
      error: (err) => console.error('Failed to load exercises', err)
    });
  }

  openLogModal(): void {
    this.newSession = {
      sessionDate: new Date().toISOString().substring(0, 10),
      title: 'Workout Session',
      durationMinutes: 60,
      notes: '',
      exercises: []
    };
    this.showModal.set(true);
  }

  closeModal(): void {
    this.showModal.set(false);
  }

  addExerciseToSession(): void {
    if (!this.selectedExerciseIdToAdd) return;
    const ex = this.allExercises().find(e => e.id === Number(this.selectedExerciseIdToAdd));
    if (!ex) return;

    const we: WorkoutExercise = {
      exerciseId: ex.id,
      exerciseName: ex.name,
      muscleGroup: ex.muscleGroup,
      equipment: ex.equipment,
      orderIndex: this.newSession.exercises.length,
      sets: [
        { setNumber: 1, weightKg: 60, reps: 10, isWarmup: false },
        { setNumber: 2, weightKg: 60, reps: 10, isWarmup: false },
        { setNumber: 3, weightKg: 60, reps: 8, isWarmup: false }
      ]
    };

    this.newSession.exercises.push(we);
    this.selectedExerciseIdToAdd = null;
  }

  removeExercise(index: number): void {
    this.newSession.exercises.splice(index, 1);
  }

  addSet(we: WorkoutExercise): void {
    const lastSet = we.sets[we.sets.length - 1];
    we.sets.push({
      setNumber: we.sets.length + 1,
      weightKg: lastSet ? lastSet.weightKg : 50,
      reps: lastSet ? lastSet.reps : 10,
      isWarmup: false
    });
  }

  removeSet(we: WorkoutExercise, index: number): void {
    we.sets.splice(index, 1);
    we.sets.forEach((s, idx) => s.setNumber = idx + 1);
  }

  calculateLiveSets(): number {
    let count = 0;
    for (const ex of this.newSession.exercises) {
      count += ex.sets.filter(s => !s.isWarmup).length;
    }
    return count;
  }

  calculateLiveReps(): number {
    let reps = 0;
    for (const ex of this.newSession.exercises) {
      for (const s of ex.sets) {
        if (!s.isWarmup && s.reps) reps += Number(s.reps);
      }
    }
    return reps;
  }

  calculateLiveVolume(): number {
    let vol = 0;
    for (const ex of this.newSession.exercises) {
      for (const s of ex.sets) {
        if (!s.isWarmup && s.weightKg && s.reps) {
          vol += (Number(s.weightKg) * Number(s.reps));
        }
      }
    }
    return vol;
  }

  saveWorkout(): void {
    if (this.newSession.exercises.length === 0) return;

    this.workoutService.createWorkout(this.newSession).subscribe({
      next: (created) => {
        this.workouts.update(prev => [created, ...prev]);
        this.closeModal();
      },
      error: (err) => console.error('Failed to save workout', err)
    });
  }

  deleteWorkout(id: number): void {
    if (!confirm('Are you sure you want to delete this workout session?')) return;

    this.workoutService.deleteWorkout(id).subscribe({
      next: () => {
        this.workouts.update(prev => prev.filter(w => w.id !== id));
      },
      error: (err) => console.error('Failed to delete workout', err)
    });
  }

  getDayNumber(dateStr: string): string {
    try {
      return new Date(dateStr).getDate().toString().padStart(2, '0');
    } catch {
      return '01';
    }
  }

  getMonthShort(dateStr: string): string {
    try {
      return new Date(dateStr).toLocaleString('default', { month: 'short' });
    } catch {
      return 'JAN';
    }
  }

  metric(value: number | null | undefined): string {
    return value === null || value === undefined ? '—' : Math.round(value).toLocaleString();
  }

  formatNumber(n: number): string {
    return Math.round(n).toLocaleString();
  }
}
