import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ProgramEditorComponent } from './program-editor.component';
import { ProgramService } from '../../services/program.service';
import { ExerciseService } from '../../services/exercise.service';
import { Exercise, Program, ProgramEditPreview } from '../../models/gym.models';

describe('ProgramEditorComponent', () => {
  let fixture: ComponentFixture<ProgramEditorComponent>;
  let component: ProgramEditorComponent;
  let programServiceMock: {
    previewEdit: ReturnType<typeof vi.fn>;
    saveEdit: ReturnType<typeof vi.fn>;
  };
  let exerciseServiceMock: {
    getExercises: ReturnType<typeof vi.fn>;
  };

  const sampleCatalog: Exercise[] = [
    {
      id: 11,
      name: 'Bench Press',
      muscleGroup: 'CHEST',
      equipment: 'BARBELL',
      description: 'Compound chest press',
      instructions: 'Press bar',
      level: 'intermediate'
    },
    {
      id: 22,
      name: 'Dumbbell Row',
      muscleGroup: 'BACK',
      equipment: 'DUMBBELL',
      description: 'Single-arm row',
      instructions: 'Row dumbbell',
      level: 'beginner'
    }
  ];

  const baseProgram: Program = {
    id: 5,
    title: 'Upper Lower',
    goal: 'muscle_gain',
    experienceLevel: 'intermediate',
    split: 'upper_lower',
    daysPerWeek: 2,
    weeks: 4,
    status: 'ACTIVE',
    currentVersionNumber: 1,
    constraints: {
      equipmentAvailable: ['barbell', 'dumbbell'],
      excludedEquipment: ['machine'],
      excludedMuscles: [],
      sessionDurationMinutes: 60
    },
    version: {
      id: 50,
      versionNumber: 1,
      origin: 'AI_GENERATED',
      days: [
        {
          id: 501,
          dayIndex: 1,
          name: 'Day 1 - Upper',
          focusMuscles: ['Chest'],
          estimatedDurationMinutes: 45,
          exercises: [
            {
              id: 5001,
              exerciseId: 11,
              exerciseName: 'Bench Press',
              equipment: 'barbell',
              primaryMuscles: ['chest'],
              sets: 4,
              repsMin: 6,
              repsMax: 10,
              rir: 2,
              restSeconds: 120
            }
          ]
        },
        {
          id: 502,
          dayIndex: 2,
          name: 'Day 2 - Pull',
          focusMuscles: ['Back'],
          estimatedDurationMinutes: 40,
          exercises: [
            {
              id: 5002,
              exerciseId: 22,
              exerciseName: 'Dumbbell Row',
              equipment: 'dumbbell',
              primaryMuscles: ['back'],
              sets: 3,
              repsMin: 8,
              repsMax: 12,
              rir: 2,
              restSeconds: 90
            }
          ]
        }
      ]
    }
  };

  beforeEach(async () => {
    programServiceMock = {
      previewEdit: vi.fn(),
      saveEdit: vi.fn()
    };
    exerciseServiceMock = {
      getExercises: vi.fn().mockReturnValue(of(sampleCatalog))
    };

    await TestBed.configureTestingModule({
      imports: [ProgramEditorComponent],
      providers: [
        { provide: ProgramService, useValue: programServiceMock },
        { provide: ExerciseService, useValue: exerciseServiceMock }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ProgramEditorComponent);
    component = fixture.componentInstance;
    component.program = structuredClone(baseProgram);
    fixture.detectChanges();
  });

  it('initializes draft from current version and supports add/remove/reorder days', () => {
    expect(component.days().length).toBe(2);
    expect(component.days()[0].name).toBe('Day 1 - Upper');

    component.addDay();
    expect(component.days().length).toBe(3);
    expect(component.days()[2].dayIndex).toBe(3);

    component.moveDay(2, -1);
    expect(component.days()[1].name).toContain('Day 3');
    expect(component.days().map(d => d.dayIndex)).toEqual([1, 2, 3]);

    component.removeDay(1);
    expect(component.days().length).toBe(2);
    expect(component.days().map(d => d.dayIndex)).toEqual([1, 2]);
  });

  it('supports replacing and adding catalog exercises into a day', () => {
    component.openPicker(0, 0);
    component.pickExercise(sampleCatalog[1]);
    expect(component.days()[0].exercises[0].exerciseId).toBe(22);
    expect(component.days()[0].exercises[0].programExerciseId).toBe(5001);

    component.openPicker(0);
    component.pickExercise(sampleCatalog[0]);
    expect(component.days()[0].exercises.length).toBe(2);
    expect(component.days()[0].exercises[1].programExerciseId).toBeUndefined();
  });

  it('calls previewEdit and renders recalculated volume, diff, and warnings', () => {
    const previewRes: ProgramEditPreview = {
      valid: true,
      baseVersionNumber: 1,
      proposedVersionNumber: 2,
      errors: [],
      warnings: [{ code: 'LOW_WEEKLY_VOLUME', message: 'chest has 4 weekly sets', severity: 'WARNING' }],
      weeklyVolumeSets: { chest: 4, back: 3 },
      estimatedDurationMinutes: { 1: 40, 2: 35 },
      diff: {
        daysAdded: 0,
        daysRemoved: 0,
        daysRenamed: 1,
        daysReordered: 0,
        exercisesAdded: 0,
        exercisesRemoved: 0,
        exercisesReplaced: 0,
        exercisesReordered: 0,
        prescriptionChanges: 1
      }
    };
    programServiceMock.previewEdit.mockReturnValue(of(previewRes));

    component.days()[0].name = 'Day 1 - Renamed';
    component.days()[0].exercises[0].sets = 5;
    component.runPreview();
    fixture.detectChanges();

    expect(programServiceMock.previewEdit).toHaveBeenCalledWith(5, expect.objectContaining({ baseVersionNumber: 1 }));
    expect(component.preview()?.valid).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('LOW_WEEKLY_VOLUME');
    expect(fixture.nativeElement.textContent).toContain('1 renamed');
  });

  it('saves edit and emits updated program, or handles 409 version conflict', () => {
    const savedEmitSpy = vi.spyOn(component.saved, 'emit');
    const updatedProgram: Program = { ...baseProgram, currentVersionNumber: 2 };
    programServiceMock.saveEdit.mockReturnValue(of(updatedProgram));

    component.saveChanges();
    expect(savedEmitSpy).toHaveBeenCalledWith(updatedProgram);

    programServiceMock.saveEdit.mockReturnValue(
      throwError(() => ({ status: 409, error: { message: 'Program changed since edit was prepared' } }))
    );
    component.saveChanges();
    fixture.detectChanges();

    expect(component.conflictDetected()).toBe(true);
    expect(component.errorMessage()).toContain('Program changed');
  });
});
