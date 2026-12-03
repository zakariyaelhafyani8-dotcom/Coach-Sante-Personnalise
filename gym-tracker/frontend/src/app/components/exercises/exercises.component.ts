import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ExerciseService } from '../../services/exercise.service';
import { Equipment, Exercise, MuscleGroup } from '../../models/gym.models';

@Component({
  selector: 'app-exercises',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <!-- Header -->
      <div class="header-section">
        <div>
          <h1 class="page-title">Exercise Directory</h1>
          <p class="page-subtitle">Explore compound and isolation movements for every muscle group</p>
        </div>
        <button class="btn btn-primary" (click)="openAddModal()">
          <i class="fa-solid fa-plus"></i>
          <span>Add Custom Exercise</span>
        </button>
      </div>

      <!-- Search & Filters -->
      <div class="search-filter-box card">
        <div class="search-input-wrap">
          <i class="fa-solid fa-magnifying-glass search-icon"></i>
          <input
            type="text"
            class="form-control search-input"
            [(ngModel)]="searchQuery"
            (ngModelChange)="onSearch()"
            placeholder="Search exercises by name (e.g. Bench Press, Squat, Curl)..."
          />
          <button *ngIf="searchQuery" class="clear-btn" (click)="clearSearch()">
            <i class="fa-solid fa-xmark"></i>
          </button>
        </div>

        <!-- Muscle Group Tabs -->
        <div class="muscle-tabs">
          <button
            class="tab-btn"
            [class.active]="selectedMuscle() === 'ALL'"
            (click)="selectMuscle('ALL')">
            <span>All Muscles</span>
            <span class="count-badge">{{ exercises().length }}</span>
          </button>
          <button
            *ngFor="let m of muscleTabs"
            class="tab-btn"
            [class.active]="selectedMuscle() === m.key"
            (click)="selectMuscle(m.key)">
            <span>{{ m.label }}</span>
            <span class="count-badge">{{ getMuscleCount(m.key) }}</span>
          </button>
        </div>
      </div>

      <!-- Exercise Grid -->
      <div class="exercise-grid">
        <div *ngFor="let ex of filteredExercises()" class="card exercise-card card-hover">
          <div class="card-top">
            <div class="badges-row">
              <span class="badge" [ngClass]="'badge-' + ex.muscleGroup">
                <i class="fa-solid fa-bullseye"></i> {{ ex.muscleGroup }}
              </span>
              <span *ngIf="ex.secondaryMuscle" class="badge badge-secondary-muscle">
                + {{ ex.secondaryMuscle }}
              </span>
              <span class="badge badge-equipment">
                <i [ngClass]="getEquipmentIcon(ex.equipment)"></i> {{ ex.equipment }}
              </span>
            </div>
            <span *ngIf="ex.isCustom" class="custom-badge" title="User created exercise">
              Custom
            </span>
          </div>

          <h3 class="exercise-name">{{ ex.name }}</h3>
          <p class="exercise-desc">{{ ex.description }}</p>

          <div class="exercise-instructions">
            <span class="instr-title"><i class="fa-solid fa-list-check"></i> Form & Technique:</span>
            <p class="instr-text">{{ ex.instructions }}</p>
          </div>

          <div class="card-bottom">
            <button class="btn btn-secondary btn-sm" (click)="goToLogWorkout(ex)">
              <i class="fa-solid fa-dumbbell"></i>
              <span>Log in Workout</span>
            </button>
          </div>
        </div>
      </div>

      <!-- Empty State -->
      <div *ngIf="filteredExercises().length === 0" class="empty-box card">
        <i class="fa-solid fa-dumbbell empty-icon"></i>
        <h3>No exercises found</h3>
        <p>No matching exercises found for your search criteria. Try a different muscle or keyword.</p>
      </div>

      <!-- Add Custom Exercise Modal -->
      <div class="modal-overlay" *ngIf="showAddModal()">
        <div class="modal-content">
          <div class="modal-header">
            <h3><i class="fa-solid fa-plus text-primary"></i> Create Custom Exercise</h3>
            <button class="btn btn-icon btn-secondary" (click)="closeAddModal()">
              <i class="fa-solid fa-xmark"></i>
            </button>
          </div>

          <form (ngSubmit)="saveCustomExercise()">
            <div class="modal-body">
              <div class="form-group">
                <label class="form-label">Exercise Name</label>
                <input type="text" class="form-control" [(ngModel)]="newExercise.name" name="name" placeholder="e.g. Bulgarian Split Squat" required />
              </div>

              <div class="grid grid-cols-2 gap-3">
                <div class="form-group">
                  <label class="form-label">Primary Muscle Group</label>
                  <select class="form-control" [(ngModel)]="newExercise.muscleGroup" name="muscleGroup" required>
                    <option *ngFor="let m of muscleTabs" [value]="m.key">{{ m.label }}</option>
                  </select>
                </div>
                <div class="form-group">
                  <label class="form-label">Secondary Muscle (Optional)</label>
                  <select class="form-control" [(ngModel)]="newExercise.secondaryMuscle" name="secondaryMuscle">
                    <option [ngValue]="undefined">None</option>
                    <option *ngFor="let m of muscleTabs" [value]="m.key">{{ m.label }}</option>
                  </select>
                </div>
              </div>

              <div class="form-group">
                <label class="form-label">Equipment</label>
                <select class="form-control" [(ngModel)]="newExercise.equipment" name="equipment" required>
                  <option value="BARBELL">Barbell</option>
                  <option value="DUMBBELL">Dumbbell</option>
                  <option value="CABLE">Cable</option>
                  <option value="MACHINE">Machine</option>
                  <option value="BODYWEIGHT">Bodyweight</option>
                  <option value="SMITH_MACHINE">Smith Machine</option>
                  <option value="KETTLEBELL">Kettlebell</option>
                  <option value="OTHER">Other</option>
                </select>
              </div>

              <div class="form-group">
                <label class="form-label">Short Description</label>
                <input type="text" class="form-control" [(ngModel)]="newExercise.description" name="description" placeholder="Compound pushing movement for upper chest..." />
              </div>

              <div class="form-group">
                <label class="form-label">Instructions & Technique</label>
                <textarea rows="3" class="form-control" [(ngModel)]="newExercise.instructions" name="instructions" placeholder="Step by step execution notes..."></textarea>
              </div>
            </div>

            <div class="modal-footer">
              <button type="button" class="btn btn-secondary" (click)="closeAddModal()">Cancel</button>
              <button type="submit" class="btn btn-primary" [disabled]="!newExercise.name">Save Exercise</button>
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
      margin-bottom: 1.5rem;
    }
    .page-title {
      font-size: 2rem;
      color: #fff;
    }
    .page-subtitle {
      color: var(--text-muted);
      font-size: 0.95rem;
    }
    .search-filter-box {
      margin-bottom: 2rem;
      padding: 1.25rem;
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
    }
    .search-input-wrap {
      position: relative;
    }
    .search-icon {
      position: absolute;
      left: 1rem;
      top: 50%;
      transform: translateY(-50%);
      color: var(--text-dim);
      font-size: 1rem;
    }
    .search-input {
      padding-left: 2.75rem;
      padding-right: 2.5rem;
      background: var(--bg-input);
      font-size: 1rem;
    }
    .clear-btn {
      position: absolute;
      right: 1rem;
      top: 50%;
      transform: translateY(-50%);
      background: none;
      border: none;
      color: var(--text-muted);
      cursor: pointer;
    }
    .muscle-tabs {
      display: flex;
      gap: 0.5rem;
      overflow-x: auto;
      padding-bottom: 0.4rem;
    }
    .tab-btn {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      padding: 0.5rem 0.9rem;
      border-radius: var(--radius-md);
      background: rgba(255, 255, 255, 0.04);
      border: 1px solid var(--border-color);
      color: var(--text-muted);
      font-size: 0.85rem;
      font-weight: 600;
      white-space: nowrap;
      cursor: pointer;
      transition: all 0.2s ease;
    }
    .tab-btn:hover {
      background: rgba(255, 255, 255, 0.08);
      color: #fff;
    }
    .tab-btn.active {
      background: var(--primary);
      color: #03202e;
      border-color: var(--primary);
      box-shadow: 0 4px 12px rgba(56, 189, 248, 0.3);
    }
    .count-badge {
      background: rgba(0, 0, 0, 0.25);
      padding: 0.15rem 0.45rem;
      border-radius: 9999px;
      font-size: 0.7rem;
    }
    .exercise-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
      gap: 1.5rem;
    }
    .exercise-card {
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      padding: 1.5rem;
      background: var(--bg-card);
      border-radius: var(--radius-lg);
    }
    .card-top {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      margin-bottom: 0.75rem;
    }
    .badges-row {
      display: flex;
      flex-wrap: wrap;
      gap: 0.4rem;
    }
    .badge-secondary-muscle {
      background: rgba(255, 255, 255, 0.05);
      color: var(--text-dim);
      border: 1px solid var(--border-color);
    }
    .custom-badge {
      font-size: 0.7rem;
      padding: 0.2rem 0.5rem;
      background: rgba(139, 92, 246, 0.2);
      color: #c4b5fd;
      border-radius: 4px;
      font-weight: 700;
      text-transform: uppercase;
    }
    .exercise-name {
      font-size: 1.25rem;
      color: #fff;
      margin-bottom: 0.4rem;
    }
    .exercise-desc {
      font-size: 0.875rem;
      color: var(--text-muted);
      margin-bottom: 1rem;
      line-height: 1.4;
    }
    .exercise-instructions {
      background: rgba(0, 0, 0, 0.2);
      border-radius: var(--radius-sm);
      padding: 0.75rem;
      margin-bottom: 1.25rem;
      font-size: 0.8rem;
    }
    .instr-title {
      font-weight: 700;
      color: var(--text-muted);
      display: flex;
      align-items: center;
      gap: 0.35rem;
      margin-bottom: 0.3rem;
    }
    .instr-text {
      color: var(--text-dim);
      line-height: 1.4;
    }
    .card-bottom {
      display: flex;
      justify-content: flex-end;
      border-top: 1px solid var(--border-color);
      padding-top: 0.75rem;
    }
    .empty-box {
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
export class ExercisesComponent implements OnInit {
  private exerciseService = inject(ExerciseService);
  private router = inject(Router);

  exercises = signal<Exercise[]>([]);
  selectedMuscle = signal<string>('ALL');
  searchQuery = '';
  showAddModal = signal(false);

  muscleTabs = [
    { key: 'CHEST', label: 'Chest' },
    { key: 'BACK', label: 'Back' },
    { key: 'LEGS', label: 'Legs' },
    { key: 'SHOULDERS', label: 'Shoulders' },
    { key: 'BICEPS', label: 'Biceps' },
    { key: 'TRICEPS', label: 'Triceps' },
    { key: 'CORE', label: 'Core' },
    { key: 'CALVES', label: 'Calves' }
  ];

  newExercise: Partial<Exercise> = {
    name: '',
    muscleGroup: 'CHEST',
    equipment: 'BARBELL',
    description: '',
    instructions: ''
  };

  ngOnInit(): void {
    this.loadExercises();
  }

  loadExercises(): void {
    this.exerciseService.getExercises().subscribe({
      next: (data) => this.exercises.set(data),
      error: (err) => console.error('Failed to load exercises', err)
    });
  }

  selectMuscle(muscle: string): void {
    this.selectedMuscle.set(muscle);
  }

  onSearch(): void {
    // Handled by filteredExercises signal/getter
  }

  clearSearch(): void {
    this.searchQuery = '';
  }

  getMuscleCount(muscleKey: string): number {
    return this.exercises().filter(e => e.muscleGroup === muscleKey).length;
  }

  filteredExercises(): Exercise[] {
    const list = this.exercises();
    const muscle = this.selectedMuscle();
    const query = this.searchQuery.toLowerCase().trim();

    return list.filter(e => {
      const matchMuscle = muscle === 'ALL' || e.muscleGroup === muscle;
      const matchQuery = !query ||
        e.name.toLowerCase().includes(query) ||
        e.equipment.toLowerCase().includes(query) ||
        (e.description && e.description.toLowerCase().includes(query));
      return matchMuscle && matchQuery;
    });
  }

  getEquipmentIcon(eq: Equipment): string {
    switch (eq) {
      case 'BARBELL': return 'fa-solid fa-dumbbell';
      case 'DUMBBELL': return 'fa-solid fa-weight-hanging';
      case 'CABLE': return 'fa-solid fa-cable-car';
      case 'MACHINE': return 'fa-solid fa-gear';
      case 'BODYWEIGHT': return 'fa-solid fa-person-running';
      default: return 'fa-solid fa-cubes-stacked';
    }
  }

  openAddModal(): void {
    this.newExercise = {
      name: '',
      muscleGroup: 'CHEST',
      equipment: 'BARBELL',
      description: '',
      instructions: ''
    };
    this.showAddModal.set(true);
  }

  closeAddModal(): void {
    this.showAddModal.set(false);
  }

  saveCustomExercise(): void {
    if (!this.newExercise.name) return;

    this.exerciseService.createCustomExercise(this.newExercise).subscribe({
      next: (created) => {
        this.exercises.update(prev => [created, ...prev]);
        this.closeAddModal();
      },
      error: (err) => console.error('Failed to create custom exercise', err)
    });
  }

  goToLogWorkout(exercise: Exercise): void {
    this.router.navigate(['/workouts'], { queryParams: { addExerciseId: exercise.id } });
  }
}
