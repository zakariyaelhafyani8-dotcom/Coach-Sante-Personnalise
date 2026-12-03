import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { WorkoutPlanService } from '../../services/workout-plan.service';
import { GenerateWorkoutRequest, WorkoutPlan, WorkoutPlanExercise } from '../../models/gym.models';

@Component({
  selector: 'app-workout-plans',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">Training Programs</h1>
          <p class="page-subtitle">Generate a personalized plan with AI or build your own program manually</p>
        </div>
        <button class="btn btn-secondary" (click)="toggleManual()">
          <i class="fa-solid fa-plus"></i> New Manual Plan
        </button>
      </div>

      <div class="grid grid-cols-3 gap-6 main-grid">
        <div class="card generate-card">
          <h3><i class="fa-solid fa-wand-magic-sparkles text-primary"></i> AI Generation</h3>
          <p class="card-desc">The exercise recommender builds a program from your profile and prompt.</p>
          <form (ngSubmit)="generate()">
            <div class="form-group">
              <label class="form-label">Title (optional)</label>
              <input class="form-control" type="text" name="title" [(ngModel)]="generateForm.title" placeholder="e.g. Summer cut plan" />
            </div>
            <div class="form-group">
              <label class="form-label">Prompt</label>
              <textarea class="form-control" name="prompt" rows="3" [(ngModel)]="generateForm.prompt"
                        placeholder="Full body hypertrophy, dumbbells only, 3 times a week"></textarea>
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div class="form-group">
                <label class="form-label">Goal</label>
                <select class="form-control" name="goal" [(ngModel)]="generateForm.goal" aria-label="Goal">
                  <option value="">Infer from profile</option>
                  <option value="muscle_gain">Muscle gain</option>
                  <option value="weight_loss">Weight loss</option>
                  <option value="strength">Strength</option>
                </select>
              </div>
              <div class="form-group">
                <label class="form-label">Target muscle</label>
                <select class="form-control" name="targetMuscle" [(ngModel)]="generateForm.targetMuscle" aria-label="Target muscle">
                  <option value="">Full body</option>
                  <option *ngFor="let muscle of muscleGroups" [value]="muscle">{{ muscle }}</option>
                </select>
              </div>
              <div class="form-group">
                <label class="form-label">Days / week</label>
                <input class="form-control" type="number" name="frequencyPerWeek" [(ngModel)]="generateForm.frequencyPerWeek" aria-label="Days per week" min="1" max="7" />
              </div>
              <div class="form-group">
                <label class="form-label">Exercises</label>
                <input class="form-control" type="number" name="exerciseCount" [(ngModel)]="generateForm.exerciseCount" aria-label="Exercises per session" min="1" max="15" />
              </div>
            </div>
            <button class="btn btn-primary" type="submit" [disabled]="generating()">
              <i class="fa-solid fa-bolt"></i> {{ generating() ? 'Generating…' : 'Generate Plan' }}
            </button>
          </form>
          <p *ngIf="error()" class="error-banner">{{ error() }}</p>
        </div>

        <div class="card plans-card col-span-2">
          <div class="section-header">
            <h3><i class="fa-solid fa-list-check text-primary"></i> My Programs</h3>
            <span class="badge badge-BACK">{{ plans().length }}</span>
          </div>

          <div *ngFor="let plan of plans()" class="plan-card">
            <div class="plan-top">
              <div>
                <strong>{{ plan.title }}</strong>
                <span class="badge badge-LEGS" *ngIf="plan.source">{{ plan.source }}</span>
                <span class="badge badge-equipment" *ngIf="plan.difficultyLevel">{{ plan.difficultyLevel }}</span>
                <p *ngIf="plan.description" class="plan-desc">{{ plan.description }}</p>
                <div class="plan-meta">
                  <span *ngIf="plan.frequencyPerWeek"><i class="fa-solid fa-calendar-week"></i> {{ plan.frequencyPerWeek }}x/week</span>
                  <span *ngIf="plan.durationMinutes"><i class="fa-solid fa-clock"></i> {{ plan.durationMinutes }} min</span>
                  <span *ngIf="plan.goal"><i class="fa-solid fa-bullseye"></i> {{ plan.goal }}</span>
                </div>
              </div>
              <button class="btn btn-danger btn-sm" (click)="deletePlan(plan.id!)" title="Delete plan">
                <i class="fa-solid fa-trash"></i>
              </button>
            </div>

            <div class="exercise-list">
              <div *ngFor="let exercise of plan.exercises; let i = index" class="exercise-row">
                <img *ngIf="exercise.imageUrl" [src]="exercise.imageUrl" [alt]="exercise.exerciseName" class="plan-thumb" loading="lazy" (error)="onImageError($event)" />
                <span class="ex-index">{{ i + 1 }}</span>
                <strong>{{ exercise.exerciseName }}</strong>
                <span class="badge badge-BACK">{{ exercise.targetSets || 3 }} × {{ exercise.targetReps || '8-12' }}</span>
                <small *ngIf="exercise.restSeconds">{{ exercise.restSeconds }}s rest</small>
                <small *ngIf="exercise.notes">{{ exercise.notes }}</small>
              </div>
              <p *ngIf="!plan.exercises.length" class="hint">No exercises in this plan.</p>
            </div>
          </div>
          <p *ngIf="plans().length === 0" class="hint">No programs yet — generate one with AI or create a manual plan.</p>
        </div>
      </div>

      <div class="modal-overlay" *ngIf="showManual()">
        <div class="modal-content modal-large">
          <div class="modal-header">
            <h3><i class="fa-solid fa-dumbbell text-primary"></i> Create Manual Program</h3>
            <button class="btn btn-icon btn-secondary" (click)="toggleManual()"><i class="fa-solid fa-xmark"></i></button>
          </div>
          <form (ngSubmit)="createPlan()">
            <div class="modal-body">
              <div class="grid grid-cols-2 gap-3">
                <div class="form-group">
                  <label class="form-label">Title</label>
                  <input class="form-control" type="text" name="manualTitle" [(ngModel)]="newPlan.title" required />
                </div>
                <div class="form-group">
                  <label class="form-label">Goal</label>
                  <input class="form-control" type="text" name="manualGoal" [(ngModel)]="newPlan.goal" placeholder="Hypertrophy, strength…" />
                </div>
                <div class="form-group">
                  <label class="form-label">Difficulty</label>
                  <select class="form-control" name="manualDifficulty" [(ngModel)]="newPlan.difficultyLevel">
                    <option value="BEGINNER">Beginner</option>
                    <option value="INTERMEDIATE">Intermediate</option>
                    <option value="ADVANCED">Advanced</option>
                  </select>
                </div>
                <div class="form-group">
                  <label class="form-label">Duration (min)</label>
                  <input class="form-control" type="number" name="manualDuration" [(ngModel)]="newPlan.durationMinutes" />
                </div>
                <div class="form-group">
                  <label class="form-label">Days / week</label>
                  <input class="form-control" type="number" name="manualFrequency" [(ngModel)]="newPlan.frequencyPerWeek" />
                </div>
                <div class="form-group">
                  <label class="form-label">Description</label>
                  <input class="form-control" type="text" name="manualDescription" [(ngModel)]="newPlan.description" />
                </div>
              </div>

              <div class="exercise-editor">
                <div class="editor-header">
                  <strong>Exercises</strong>
                  <button type="button" class="btn btn-secondary btn-sm" (click)="addExercise()">
                    <i class="fa-solid fa-plus"></i> Add exercise
                  </button>
                </div>
                <div *ngFor="let exercise of newPlan.exercises; let i = index" class="editor-row">
                  <input class="form-control" type="text" [name]="'exName' + i" [(ngModel)]="exercise.exerciseName" placeholder="Exercise name" required />
                  <input class="form-control" type="number" [name]="'exSets' + i" [(ngModel)]="exercise.targetSets" placeholder="Sets" />
                  <input class="form-control" type="text" [name]="'exReps' + i" [(ngModel)]="exercise.targetReps" placeholder="Reps" />
                  <input class="form-control" type="number" [name]="'exRest' + i" [(ngModel)]="exercise.restSeconds" placeholder="Rest (s)" />
                  <button type="button" class="btn btn-danger btn-sm" (click)="removeExercise(i)"><i class="fa-solid fa-xmark"></i></button>
                </div>
              </div>
            </div>
            <div class="modal-footer">
              <button type="button" class="btn btn-secondary" (click)="toggleManual()">Cancel</button>
              <button type="submit" class="btn btn-primary" [disabled]="!newPlan.title || saving()">
                {{ saving() ? 'Saving…' : 'Save Program' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .header-section { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1.5rem; gap: 1rem; }
    .page-title { font-size: 2rem; color: #fff; }
    .page-subtitle { color: var(--text-muted); font-size: 0.95rem; }
    .main-grid { align-items: start; }
    .col-span-2 { grid-column: span 2; }
    .card h3 { font-size: 1.1rem; color: #fff; margin-bottom: 0.35rem; display: flex; align-items: center; gap: 0.5rem; }
    .card-desc { font-size: 0.8rem; color: var(--text-dim); margin-bottom: 1rem; }
    .generate-card, .plans-card { padding: 1.5rem; }
    .error-banner { color: #f87171; font-size: 0.8rem; margin-top: 0.75rem; }
    .section-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1rem; }
    .plan-card { border: 1px solid var(--border-color); background: rgba(255,255,255,0.02); border-radius: var(--radius-md); padding: 1rem; margin-bottom: 0.75rem; }
    .plan-top { display: flex; justify-content: space-between; gap: 1rem; }
    .plan-top strong { color: #fff; font-size: 1rem; margin-right: 0.5rem; }
    .plan-desc { font-size: 0.8rem; color: var(--text-muted); margin-top: 0.4rem; }
    .plan-meta { display: flex; gap: 1rem; flex-wrap: wrap; font-size: 0.75rem; color: var(--text-dim); margin-top: 0.5rem; }
    .exercise-list { margin-top: 0.75rem; border-top: 1px dashed var(--border-color); padding-top: 0.5rem; }
    .exercise-row { display: flex; align-items: center; gap: 0.6rem; flex-wrap: wrap; padding: 0.35rem 0; font-size: 0.8rem; }
    .plan-thumb { width: 44px; height: 44px; object-fit: cover; border-radius: var(--radius-sm); flex-shrink: 0; background: rgba(255,255,255,0.05); }
    .exercise-row strong { color: #fff; }
    .exercise-row small { color: var(--text-dim); }
    .ex-index { width: 22px; height: 22px; border-radius: 50%; background: var(--primary); color: #03202e; font-size: 0.7rem; font-weight: 700; display: flex; align-items: center; justify-content: center; }
    .hint { color: var(--text-dim); font-size: 0.85rem; }
    .modal-large { max-width: 850px; }
    .exercise-editor { margin-top: 1rem; border: 1px dashed var(--border-color); border-radius: var(--radius-md); padding: 1rem; }
    .editor-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 0.75rem; color: #fff; }
    .editor-row { display: grid; grid-template-columns: 2.5fr 0.7fr 1fr 0.9fr auto; gap: 0.5rem; margin-bottom: 0.5rem; }
    .editor-row .form-control { padding: 0.5rem 0.65rem; font-size: 0.8rem; }
    @media (max-width: 1024px) { .main-grid { grid-template-columns: 1fr; } .col-span-2 { grid-column: auto; } }
    @media (max-width: 640px) { .editor-row { grid-template-columns: 1fr 1fr; } }
  `]
})
export class WorkoutPlansComponent implements OnInit {
  private workoutPlanService = inject(WorkoutPlanService);

  plans = signal<WorkoutPlan[]>([]);
  showManual = signal(false);
  generating = signal(false);
  saving = signal(false);
  error = signal<string | null>(null);

  generateForm: GenerateWorkoutRequest = {
    title: '',
    prompt: '',
    goal: '',
    targetMuscle: '',
    frequencyPerWeek: 3,
    exerciseCount: 5
  };

  newPlan: WorkoutPlan = this.emptyPlan();

  muscleGroups = ['CHEST', 'BACK', 'LEGS', 'SHOULDERS', 'BICEPS', 'TRICEPS', 'CORE', 'FULL_BODY'];

  ngOnInit(): void {
    this.loadPlans();
  }

  private emptyPlan(): WorkoutPlan {
    return {
      title: '',
      description: '',
      goal: '',
      difficultyLevel: 'BEGINNER',
      durationMinutes: 60,
      frequencyPerWeek: 3,
      exercises: [{ exerciseName: '', targetSets: 3, targetReps: '8-12', restSeconds: 90, orderIndex: 0 }]
    };
  }

  loadPlans(): void {
    this.workoutPlanService.getPlans().subscribe({
      next: plans => this.plans.set(plans),
      error: err => console.error('Failed to load workout plans', err)
    });
  }

  generate(): void {
    this.generating.set(true);
    this.error.set(null);
    this.workoutPlanService.generatePlan(this.generateForm).subscribe({
      next: plan => {
        this.plans.update(prev => [plan, ...prev]);
        this.generating.set(false);
      },
      error: err => {
        this.error.set(err?.error?.message || 'Could not generate the workout plan.');
        this.generating.set(false);
      }
    });
  }

  toggleManual(): void {
    if (!this.showManual()) {
      this.newPlan = this.emptyPlan();
    }
    this.showManual.update(value => !value);
  }

  addExercise(): void {
    const exercise: WorkoutPlanExercise = {
      exerciseName: '',
      targetSets: 3,
      targetReps: '8-12',
      restSeconds: 90,
      orderIndex: this.newPlan.exercises.length
    };
    this.newPlan.exercises.push(exercise);
  }

  removeExercise(index: number): void {
    this.newPlan.exercises.splice(index, 1);
  }

  createPlan(): void {
    this.saving.set(true);
    this.workoutPlanService.createPlan(this.newPlan).subscribe({
      next: plan => {
        this.plans.update(prev => [plan, ...prev]);
        this.saving.set(false);
        this.showManual.set(false);
      },
      error: err => {
        this.error.set(err?.error?.message || 'Could not save the workout plan.');
        this.saving.set(false);
      }
    });
  }

  deletePlan(id: number): void {
    if (!confirm('Delete this workout plan?')) return;
    this.workoutPlanService.deletePlan(id).subscribe({
      next: () => this.plans.update(prev => prev.filter(plan => plan.id !== id)),
      error: err => console.error('Failed to delete workout plan', err)
    });
  }

  onImageError(event: Event): void {
    (event.target as HTMLImageElement).style.display = 'none';
  }
}
