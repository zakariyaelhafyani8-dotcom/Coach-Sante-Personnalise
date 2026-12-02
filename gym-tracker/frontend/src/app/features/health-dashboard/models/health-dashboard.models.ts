export type HealthPeriodType = 'TODAY' | 'LAST_7_DAYS' | 'LAST_30_DAYS' | 'LAST_90_DAYS' | 'CUSTOM';
export type HealthTrendMetric = 'CALORIES' | 'PROTEIN' | 'CARBOHYDRATES' | 'FAT' | 'FIBER' | 'WORKOUTS' | 'DURATION' | 'WEIGHT' | 'BODY_FAT_PCT' | 'WAIST_CM' | 'CHEST_CM' | 'ARM_CM';

export interface HealthPeriod {
  period: HealthPeriodType;
  from?: string;
  to?: string;
  timezone: string;
}

export interface HealthPeriodDto {
  referenceDate: string;
  start: string;
  end: string;
  timezone: string;
  period: string;
  periodDays: number;
}

export interface HealthDataAvailabilityDto {
  nutrition: boolean;
  workouts: boolean;
  bodyProgress: boolean;
  activeGoals: boolean;
  completeNutrition: boolean;
  completeWorkoutDuration: boolean;
  completeVolume: boolean;
  dataAvailable: boolean;
}

export interface CaloriesSummaryDto { consumed?: number | null; target?: number | null; remaining?: number | null; completionPercentage?: number | null; }
export interface MacroSummaryDto { consumed?: number | null; target?: number | null; }
export interface DailyNutritionSummaryDto {
  date: string; timezone: string; calories: CaloriesSummaryDto; proteinG: MacroSummaryDto; carbohydratesG: MacroSummaryDto; fatG: MacroSummaryDto; fiberG: MacroSummaryDto; mealCount: number; entryCount: number; hasPartialNutritionData: boolean;
}

export interface HealthNutritionSummaryDto {
  start: string; end: string; periodDays: number; dailySummaries: DailyNutritionSummaryDto[]; calories?: number | null; dailyTargetCalories?: number | null; targetCaloriesTotal?: number | null; remainingCalories?: number | null; completionPercentage?: number | null; proteinG?: number | null; dailyTargetProteinG?: number | null; carbohydratesG?: number | null; dailyTargetCarbohydrateG?: number | null; fatG?: number | null; dailyTargetFatG?: number | null; fiberG?: number | null; dailyTargetFiberG?: number | null; mealCount: number; entryCount: number; daysWithConsumption: number; daysWithoutRecordedConsumption: number; averageDailyCaloriesOnRecordedDays?: number | null; averageDailyProteinGOnRecordedDays?: number | null; averageDailyCarbohydratesGOnRecordedDays?: number | null; averageDailyFatGOnRecordedDays?: number | null; averageDailyFiberGOnRecordedDays?: number | null; hasPartialNutritionData: boolean; dataAvailable: boolean; targetsAvailable: boolean;
}

export interface HealthWorkoutSummaryDto {
  start: string; end: string; periodDays: number; totalSessions: number; sessionsPerWeek?: number | null; averageSessionsPerWeek?: number | null; totalDurationMinutes?: number | null; averageDurationMinutes?: number | null; durationRecordedSessions: number; durationDataAvailable: boolean; totalExercises: number; totalSets: number; totalReps: number; totalVolumeKg?: number | null; volumeUnit: string; volumeDataAvailable: boolean; daysTraining: number; activeDays: number; workoutDays: string[]; sessionTypeDistribution: Record<string, number>; sessionTypeAvailable: boolean; completedStatusAvailable: boolean; dataAvailable: boolean; hasUnknownData: boolean;
}

export interface HealthMeasurementPointDto { date: string; metric: string; value?: number | null; unit: string; }
export interface HealthMeasurementDto { metric: string; label: string; unit: string; firstValue?: number | null; lastValue?: number | null; firstDate?: string | null; lastDate?: string | null; change?: number | null; changePercentage?: number | null; records: number; dataAvailable: boolean; history: HealthMeasurementPointDto[]; }
export interface HealthBodyProgressDto { start: string; end: string; latestWeightKg?: number | null; firstWeightKgInPeriod?: number | null; lastWeightKgInPeriod?: number | null; weightChangeKg?: number | null; weightChangePercentage?: number | null; lastWeightRecordDate?: string | null; records: number; dataAvailable: boolean; measurements: HealthMeasurementDto[]; history: HealthMeasurementPointDto[]; }

export interface NutritionGoalDto { id?: number; dailyCalories?: number | null; proteinGoal?: number | null; carbohydrateGoal?: number | null; fatGoal?: number | null; fiberGoal?: number | null; effectiveFrom?: string | null; active?: boolean | null; version?: number; }
export interface HealthGoalDto { id?: number | null; goalType: string; category: string; targetMetric?: string | null; targetValue?: number | null; unit?: string | null; currentValue?: number | null; progressPercentage?: number | null; effectiveFrom?: string | null; active?: boolean | null; version?: number | null; notes?: string | null; progressAvailable: boolean; explanation: string; }
export interface HealthGoalsSummaryDto { activeGoals: HealthGoalDto[]; nutritionGoal?: NutritionGoalDto | null; sportGoals: HealthGoalDto[]; bodyGoals: HealthGoalDto[]; activeGoalCount: number; nutritionGoalAvailable: boolean; sportGoalAvailable: boolean; bodyGoalAvailable: boolean; dataAvailable: boolean; }

export interface HealthAdherenceDto {
  start: string; end: string; periodDays: number; daysWithMeals: number; daysWithWorkouts: number; activeDays: number; daysWithNoRecordedMeals: number; daysWithNoRecordedWorkouts: number; unrecordedDays: number; nutritionRegularity?: number | null; sportRegularity?: number | null; activeDayRegularity?: number | null; sessionsCompleted?: number | null; sessionsTarget?: number | null; sportAdherence?: number | null; nutritionAdherence?: number | null; consecutiveMealDays: number; consecutiveWorkoutDays: number; consecutiveActiveDays: number; nutritionDataAvailable: boolean; sportDataAvailable: boolean; denominatorReliable: boolean; dataAvailable: boolean; mealDays: string[]; workoutDays: string[]; activeDayList: string[]; explanation: string;
}

export interface HealthTrendPointDto { date: string; value?: number | null; unit: string; dataAvailable: boolean; hasPartialNutritionData: boolean; source: string; }
export interface HealthTrendDto { metric: string; unit: string; period: HealthPeriodDto; points: HealthTrendPointDto[]; dataAvailable: boolean; hasPartialNutritionData: boolean; firstValue?: number | null; lastValue?: number | null; change?: number | null; changePercentage?: number | null; trend?: 'UP' | 'DOWN' | 'STABLE' | null; }
export interface HealthTrendsResponseDto { period: HealthPeriodDto; trends: HealthTrendDto[]; dataAvailable: boolean; }
export interface HealthInsightDto { type: string; title: string; description: string; value?: unknown; unit?: string | null; period: HealthPeriodDto; severity?: string | null; dataAvailable: boolean; explanation: string; }
export interface HealthInsightsResponseDto { period: HealthPeriodDto; insights: HealthInsightDto[]; dataAvailable: boolean; }
export interface HealthOverviewDto { period: HealthPeriodDto; nutrition: HealthNutritionSummaryDto; workouts: HealthWorkoutSummaryDto; bodyProgress: HealthBodyProgressDto; goals: HealthGoalsSummaryDto; adherence: HealthAdherenceDto; trendsAvailable: boolean; availability: HealthDataAvailabilityDto; }
export type HealthDashboardDto = HealthOverviewDto;
