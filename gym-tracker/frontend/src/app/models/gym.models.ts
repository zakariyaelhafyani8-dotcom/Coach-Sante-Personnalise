export type MuscleGroup =
  | 'CHEST'
  | 'BACK'
  | 'LEGS'
  | 'SHOULDERS'
  | 'BICEPS'
  | 'TRICEPS'
  | 'CORE'
  | 'CALVES'
  | 'FULL_BODY';

export type Equipment =
  | 'BARBELL'
  | 'DUMBBELL'
  | 'CABLE'
  | 'MACHINE'
  | 'BODYWEIGHT'
  | 'SMITH_MACHINE'
  | 'KETTLEBELL'
  | 'OTHER';

export interface User {
  id: number;
  email: string;
  fullName: string;
}

export interface UserProfile {
  id: number;
  email: string;
  fullName: string;
  age?: number;
  gender?: string;
  heightCm?: number;
  weightKg?: number;
  targetWeightKg?: number;
  fitnessGoal?: string;
  experienceLevel?: string;
  bmi?: number;
  bmiCategory?: string;
  totalWorkouts: number;
  memberSince?: string;
}

export interface AuthResponse {
  token: string;
  type: string;
  id: number;
  email: string;
  fullName: string;
}

export interface Exercise {
  id: number;
  externalId?: string;
  name: string;
  muscleGroup: MuscleGroup;
  secondaryMuscle?: MuscleGroup;
  equipment: Equipment;
  description: string;
  instructions: string;
  imageUrl?: string;
  level?: string;
  category?: string;
  isCustom?: boolean;
}

export interface ExerciseSet {
  id?: number;
  setNumber: number;
  weightKg: number;
  reps: number;
  rpe?: number;
  isWarmup?: boolean;
}

export interface WorkoutExercise {
  id?: number;
  exerciseId: number;
  exerciseName?: string;
  muscleGroup?: MuscleGroup;
  equipment?: Equipment;
  orderIndex: number;
  notes?: string;
  sets: ExerciseSet[];
}

export interface WorkoutSession {
  id?: number;
  sessionDate: string;
  title: string;
  notes?: string;
  durationMinutes?: number;
  programVersionId?: number;
  programDayId?: number;
  weekIndex?: number;
  exercises: WorkoutExercise[];
  totalSets?: number;
  totalReps?: number;
  totalVolumeKg?: number;
}

export interface GrowthDataPoint {
  date: string;
  exerciseName: string;
  muscleGroup: MuscleGroup;
  maxWeight: number;
  totalReps: number;
  volumeKg: number;
  estimated1RM: number;
  setsCount: number;
  bestReps: number;
}

export interface MuscleStats {
  muscleGroup: MuscleGroup;
  displayName: string;
  totalSets: number;
  totalVolumeKg: number;
  maxWeightKg: number;
  workoutsCount: number;
  topExercise: string;
}

export interface PersonalRecord {
  exerciseName: string;
  muscleGroup: MuscleGroup;
  maxWeightKg: number;
  repsAtMaxWeight: number;
  maxVolumeKg: number;
  achievedDate: string;
}

export interface AnalyticsResponse {
  period: string;
  startDate: string;
  endDate: string;
  selectedMuscle?: MuscleGroup;
  timeline: GrowthDataPoint[];
  muscleStats: MuscleStats[];
  totalWorkouts: number;
  totalSets: number;
  totalReps: number;
  totalVolumeKg: number;
  personalRecords: PersonalRecord[];
}

export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  enabled?: boolean;
  roles?: string[];
  createdAt?: string;
}

export interface HealthProfile {
  id?: number;
  userId?: number;
  email?: string;
  fullName?: string;
  age?: number;
  gender?: string;
  heightCm?: number;
  weightKg?: number;
  targetWeightKg?: number;
  fitnessGoal?: string;
  experienceLevel?: string;
  activityLevel?: string;
  physicalActivityScore?: number;
  dietaryPreference?: string;
  sleepGoalHours?: number;
  restingHeartRate?: number;
  sleepDisorder?: string;
  occupation?: string;
  bmi?: number;
  bmiCategory?: string;
  updatedAt?: string;
}

export interface UserGoal {
  id?: number;
  goalType: string;
  targetWeightKg?: number;
  dailyCalorieTarget?: number;
  dailyProteinG?: number;
  weeklyWorkoutTarget?: number;
  active?: boolean;
  notes?: string;
  createdAt?: string;
}

export interface WorkoutPlanExercise {
  id?: number;
  exerciseId?: number;
  externalExerciseId?: string;
  exerciseName: string;
  imageUrl?: string;
  orderIndex?: number;
  targetSets?: number;
  targetReps?: string;
  restSeconds?: number;
  notes?: string;
}

export interface WorkoutPlan {
  id?: number;
  title: string;
  description?: string;
  goal?: string;
  difficultyLevel?: string;
  durationMinutes?: number;
  frequencyPerWeek?: number;
  source?: string;
  exercises: WorkoutPlanExercise[];
  createdAt?: string;
}

export interface GenerateWorkoutRequest {
  title?: string;
  prompt?: string;
  goal?: string;
  targetMuscle?: string;
  frequencyPerWeek?: number;
  exerciseCount?: number;
}

export interface FoodItem {
  id: number;
  slug?: string;
  name: string;
  category?: string;
  servingLabel?: string;
  servingG?: number;
  kcal?: number;
  proteinG?: number;
  fiberG?: number;
  carbsG?: number;
  fatG?: number;
  sugarG?: number;
  satFatG?: number;
  sodiumMg?: number;
  magnesiumMg?: number;
  potassiumMg?: number;
  createdAt?: string;
  description?: string;
  brand?: string;
  barcode?: string;
  referenceUnit?: ReferenceUnit;
  nutritionBasis?: NutritionBasis;
  sourceType?: FoodSourceType;
  externalProvider?: string;
  externalId?: string;
  externalSourceUrl?: string;
  ownerUserId?: number;
  updatedAt?: string;
  version?: number;
}

export type Food = FoodItem;

export type FoodSourceType = 'INTERNAL' | 'EXTERNAL_IMPORTED' | 'CUSTOM';
export type NutritionBasis = 'PER_100_G' | 'PER_100_ML' | 'PER_SERVING' | 'UNKNOWN';
export type ReferenceUnit = 'g' | 'ml';

export interface FoodNutrition {
  kcal?: number;
  proteinG?: number;
  carbohydratesG?: number;
  fatG?: number;
  fiberG?: number;
  sugarG?: number;
  saturatedFatG?: number;
  sodiumMg?: number;
  magnesiumMg?: number;
  potassiumMg?: number;
}

export interface FoodDto {
  id: number;
  slug?: string;
  name: string;
  description?: string;
  brand?: string;
  barcode?: string;
  category?: string;
  caloriesPer100g?: number;
  proteinPer100g?: number;
  carbohydratesPer100g?: number;
  fatPer100g?: number;
  fiberPer100g?: number;
  sugarPer100g?: number;
  saturatedFatPer100g?: number;
  sodiumPer100g?: number;
  magnesiumPer100g?: number;
  potassiumPer100g?: number;
  caloriesPer100ml?: number;
  proteinPer100ml?: number;
  carbohydratesPer100ml?: number;
  fatPer100ml?: number;
  fiberPer100ml?: number;
  sugarPer100ml?: number;
  saturatedFatPer100ml?: number;
  sodiumPer100ml?: number;
  magnesiumPer100ml?: number;
  potassiumPer100ml?: number;
  caloriesPerServing?: number;
  proteinPerServing?: number;
  carbohydratesPerServing?: number;
  fatPerServing?: number;
  fiberPerServing?: number;
  sugarPerServing?: number;
  saturatedFatPerServing?: number;
  sodiumPerServing?: number;
  magnesiumPerServing?: number;
  potassiumPerServing?: number;
  referenceUnit?: ReferenceUnit;
  nutritionBasis: NutritionBasis;
  sourceType: FoodSourceType;
  externalProvider?: string;
  externalId?: string;
  externalSourceUrl?: string;
  servingLabel?: string;
  servingGrams?: number;
  servingMl?: number;
  ownerUserId?: number;
  createdAt?: string;
  updatedAt?: string;
  version?: number;
}

export interface FoodCatalogPage {
  content: FoodDto[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface CustomFoodRequest {
  name: string;
  description?: string;
  brand?: string;
  barcode?: string;
  category?: string;
  referenceUnit: ReferenceUnit;
  nutritionBasis: NutritionBasis;
  calories?: number;
  proteinG?: number;
  carbohydratesG?: number;
  fatG?: number;
  fiberG?: number;
  sugarG?: number;
  saturatedFatG?: number;
  sodiumMg?: number;
  magnesiumMg?: number;
  potassiumMg?: number;
  servingLabel?: string;
  servingAmount?: number;
}

export interface ExternalFoodDto {
  externalProvider: string;
  externalId?: string;
  name: string;
  description?: string;
  brand?: string;
  barcode?: string;
  category?: string;
  nutritionBasis: NutritionBasis;
  referenceUnit: ReferenceUnit;
  nutrition: FoodNutrition;
  servingLabel?: string;
  servingGrams?: number;
  externalSourceUrl?: string;
  missingFields: string[];
  alreadyImported: boolean;
}

export type ExternalFood = ExternalFoodDto;

export interface FoodImportRequest {
  externalProvider: string;
  externalId: string;
  barcode?: string;
}

export interface FoodImportResult {
  food: FoodDto;
  duplicate: boolean;
  message: string;
}

export interface MlFoodImportRequest {
  dryRun: boolean;
  page: number;
  size: number;
}

export interface MlFoodImportReport {
  totalCandidates: number;
  imported: number;
  skippedExisting: number;
  invalid: number;
  unknownNutritionBasis: number;
  page: number;
  size: number;
  nextOffset: number;
  dryRun: boolean;
}

export interface MealItem {
  id?: number;
  foodSlug?: string;
  foodName: string;
  category?: string;
  mealType?: string;
  dayIndex?: number;
  servings?: number;
  kcal?: number;
  proteinG?: number;
  carbsG?: number;
  fatG?: number;
  score?: number;
  matchedReason?: string;
}

export interface NutritionPlan {
  id?: number;
  title: string;
  goal: string;
  diet?: string;
  dailyCalories?: number;
  notes?: string;
  planType?: string;
  daysCount?: number;
  meals: MealItem[];
  createdAt?: string;
}

export type NutritionPlanType = 'daily' | 'weekly';

export interface NutritionPlanGenerateRequest {
  planType: NutritionPlanType;
  goal?: string;
  diet?: string;
  mealsPerDay?: number;
  dailyCalories?: number;
  excludedCategories?: string[];
  days?: number;
  seed?: number;
}

export interface NutritionMacros {
  proteinG?: number;
  carbsG?: number;
  fatG?: number;
}

export interface NutritionMealRecommendation {
  mealType: string;
  foodSlug?: string;
  foodName: string;
  category?: string;
  servingLabel?: string;
  servingG?: number;
  servings?: number;
  kcal?: number;
  proteinG?: number;
  carbsG?: number;
  fatG?: number;
  score?: number;
  matchedReason?: string;
}

export interface NutritionDayRecommendation {
  dayIndex: number;
  dayName: string;
  totalKcal?: number;
  totalProteinG?: number;
  totalCarbsG?: number;
  totalFatG?: number;
  meals: NutritionMealRecommendation[];
}

export interface NutritionPlanRecommendation {
  generatorVersion?: string;
  planType: string;
  daysCount: number;
  title: string;
  goal: string;
  inferred?: boolean;
  diet?: string;
  seed?: number;
  targetDailyCalories?: number;
  targetMacros?: NutritionMacros;
  averageDailyCalories?: number;
  averageMacros?: NutritionMacros;
  days: NutritionDayRecommendation[];
  assumptions?: string[];
}

export interface LifestyleRecord {
  id?: number;
  recordedDate?: string;
  age?: number;
  sleepDuration?: number;
  qualityOfSleep?: number;
  physicalActivityLevel?: number;
  stressLevel?: number;
  heartRate?: number;
  dailySteps?: number;
  clusterId?: number;
  clusterLabel?: string;
  fitScore?: number;
  distance?: number;
  traitsJson?: string;
  strengthsJson?: string;
  risksJson?: string;
  adviceJson?: string;
  createdAt?: string;
}

export interface SleepRecord {
  id?: number;
  recordDate?: string;
  durationHours: number;
  qualityScore: number;
  sleepDisorder?: string;
  notes?: string;
  createdAt?: string;
}

export interface DailyActivity {
  id?: number;
  activityDate?: string;
  steps?: number;
  activeMinutes?: number;
  caloriesBurned?: number;
  restingHeartRate?: number;
  stressLevel?: number;
  createdAt?: string;
}

export interface ProgressRecord {
  id?: number;
  recordDate?: string;
  weightKg: number;
  bodyFatPct?: number;
  waistCm?: number;
  chestCm?: number;
  armCm?: number;
  notes?: string;
  createdAt?: string;
}

export interface ParsedRequest {
  intent?: string;
  primary_muscles?: string[];
  secondary_muscles?: string[];
  equipment?: string[];
  excluded_equipment?: string[];
  excluded_muscles?: string[];
  goals?: string[];
  level?: string;
  category?: string;
  force_type?: string;
  mechanic?: string;
  body_part?: string;
  duration_minutes?: number;
  location?: string;
  frequency?: string;
  exercises?: string[];
  injuries?: string[];
  preferences?: string[];
  evidence?: Record<string, string[]>;
  intent_confidence?: number;
  missing_information?: string[];
  recommender_request?: string;
}

export interface AiExercise {
  exercise_id?: string;
  name: string;
  score?: number;
  matched?: string;
  description?: string;
  image_url?: string;
}

export interface CoachRequest {
  message: string;
  topN?: number;
  lambda?: number;
}

export interface CoachResponse {
  reply: string;
  parsed?: ParsedRequest;
  recommendations: AiExercise[];
  timestamp?: string;
}

export interface CoachMessage {
  id?: number;
  sender: string;
  message: string;
  parsedIntent?: string;
  parsedJson?: string;
  recommendationsJson?: string;
  createdAt?: string;
}

export interface ExerciseRecommendRequest {
  request: string;
  topN?: number;
  lambda?: number;
  excludedEquipment?: string[];
  excludedMuscles?: string[];
}

export interface ExerciseRecResponse {
  request: string;
  profile_id?: number;
  top_n?: number;
  count?: number;
  recommendations: AiExercise[];
}

export interface NutritionRecommendRequest {
  goal?: string;
  diet?: string;
  topN?: number;
  excludedCategories?: string[];
}

export interface NutritionRecResponse {
  profile_id?: number;
  goal?: string;
  inferred?: boolean;
  count?: number;
  items: Record<string, unknown>[];
}

export interface LifestyleAnalyzeRequest {
  age?: number;
  sleepDuration?: number;
  qualityOfSleep?: number;
  physicalActivityLevel?: number;
  stressLevel?: number;
  heartRate?: number;
  dailySteps?: number;
}

export interface LifestyleAnalyzeResponse {
  profile_id?: number;
  cluster?: number;
  label?: string;
  fit?: number;
  distance?: number;
  traits?: string[];
  values?: Record<string, unknown>;
  cluster_summary?: Record<string, unknown>;
  strengths?: string[];
  risks?: string[];
  advice?: string[];
  neighbors?: Record<string, unknown>[];
}

export interface AiHealth {
  nlp?: Record<string, unknown>;
  exercise?: Record<string, unknown>;
  nutrition?: Record<string, unknown>;
  lifestyle?: Record<string, unknown>;
}

export interface TimelineEvent {
  type: string;
  referenceId?: number;
  title: string;
  details?: string;
  timestamp: string;
}

export interface RecommendationHistory {
  id: number;
  serviceType: string;
  summary?: string;
  requestPayload?: string;
  responsePayload?: string;
  createdAt: string;
}

export interface HistoryResponse {
  timeline: TimelineEvent[];
  recommendations: RecommendationHistory[];
}

export interface AppNotification {
  id: number;
  title: string;
  message: string;
  category?: string;
  isRead?: boolean;
  createdAt: string;
}


export interface ProgramRequest {
  request: string;
  goal?: string;
  experienceLevel?: string;
  daysPerWeek?: number;
  sessionDurationMinutes?: number;
  weeks?: number;
  exercisesPerDay?: number;
  split?: string;
  equipmentAvailable?: string[];
  excludedEquipment?: string[];
  excludedMuscles?: string[];
  seed?: number;
}

export interface ProgramExercise {
  id?: number;
  exerciseId?: number;
  externalExerciseId?: string;
  exerciseName: string;
  description?: string;
  imageUrl?: string;
  primaryMuscles?: string[];
  secondaryMuscles?: string[];
  equipment?: string;
  level?: string;
  isCompound?: boolean;
  orderIndex?: number;
  sets: number;
  repsMin: number;
  repsMax: number;
  rir?: number;
  restSeconds: number;
  tempo?: string;
  progressionNote?: string;
  matched?: string;
}

export interface ProgramDay {
  id?: number;
  dayIndex: number;
  name: string;
  focusMuscles?: string[];
  estimatedDurationMinutes?: number;
  exercises: ProgramExercise[];
}

export interface ProgramVersion {
  id?: number;
  versionNumber: number;
  origin?: string;
  generatorVersion?: string;
  seed?: number;
  progressionType?: string;
  deloadWeek?: number;
  weeklyLoadIncrementPct?: number;
  weeklySetIncrement?: number;
  reassessment?: string;
  weeklyVolumeSets?: Record<string, number>;
  assumptions?: string[];
  notes?: string;
  days: ProgramDay[];
  createdAt?: string;
}

export interface ProgramConstraints {
  sessionDurationMinutes?: number;
  daysPerWeek?: number;
  equipmentAvailable?: string[];
  excludedEquipment?: string[];
  excludedMuscles?: string[];
}

export interface Program {
  id?: number;
  title: string;
  goal?: string;
  experienceLevel?: string;
  split?: string;
  daysPerWeek: number;
  weeks: number;
  status: string;
  source?: string;
  currentVersionNumber: number;
  generatorVersion?: string;
  seed?: number;
  startDate?: string;
  createdAt?: string;
  updatedAt?: string;
  constraints?: ProgramConstraints;
  version?: ProgramVersion;
  versions?: ProgramVersion[];
}

export interface ProgramSummary {
  id: number;
  title: string;
  goal?: string;
  split?: string;
  daysPerWeek: number;
  weeks: number;
  status: string;
  currentVersionNumber: number;
  totalExercises?: number;
  weeklyVolumeSets?: Record<string, number>;
  startDate?: string;
  createdAt?: string;
}

export interface ProgramEvaluation {
  programId: number;
  currentVersionNumber: number;
  plannedSessions: number;
  completedSessions: number;
  adherencePct: number;
  feedbackCount: number;
  averageDifficulty?: number;
  averagePain?: number;
  averageCompletionPct?: number;
  reassessmentDue: boolean;
  recommendation: string;
  reasons: string[];
}

export interface ProgramFeedback {
  id?: number;
  programId?: number;
  weekIndex?: number;
  dayIndex?: number;
  difficulty?: number;
  painLevel?: number;
  completionPct?: number;
  notes?: string;
  createdAt?: string;
}

export interface ProgramAdaptation {
  id: number;
  fromVersion?: number;
  toVersion?: number;
  origin?: string;
  reason?: string;
  changesJson?: string;
  createdAt: string;
}

export interface ProgramEditExerciseInput {
  programExerciseId?: number;
  exerciseId: number;
  sets: number;
  repsMin: number;
  repsMax: number;
  rir: number;
  restSeconds: number;
}

export interface ProgramEditDayInput {
  programDayId?: number;
  dayIndex: number;
  name: string;
  focusMuscles: string[];
  exercises: ProgramEditExerciseInput[];
}

export interface ProgramEditRequest {
  baseVersionNumber: number;
  notes?: string;
  days: ProgramEditDayInput[];
}

export interface ProgramEditIssue {
  code: string;
  message: string;
  severity: 'ERROR' | 'WARNING' | string;
  dayIndex?: number;
  exerciseId?: number;
  muscle?: string;
}

export interface ProgramEditDiff {
  daysAdded: number;
  daysRemoved: number;
  daysRenamed: number;
  daysReordered: number;
  exercisesAdded: number;
  exercisesRemoved: number;
  exercisesReplaced: number;
  exercisesReordered: number;
  prescriptionChanges: number;
}

export interface ProgramEditPreview {
  valid: boolean;
  baseVersionNumber: number;
  proposedVersionNumber: number;
  errors: ProgramEditIssue[];
  warnings: ProgramEditIssue[];
  weeklyVolumeSets: Record<string, number>;
  estimatedDurationMinutes: Record<number, number>;
  diff: ProgramEditDiff;
}

export enum MealType {
  BREAKFAST = 'BREAKFAST',
  LUNCH = 'LUNCH',
  DINNER = 'DINNER',
  SNACK = 'SNACK'
}

export type NutritionHistoryPeriod =
  | 'TODAY'
  | 'LAST_7_DAYS'
  | 'LAST_30_DAYS'
  | 'LAST_90_DAYS'
  | 'CUSTOM';

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first?: boolean;
  last?: boolean;
  numberOfElements?: number;
  empty?: boolean;
}

export interface NutritionTotals {
  calories?: number | null;
  proteinG?: number | null;
  carbohydratesG?: number | null;
  fatG?: number | null;
  fiberG?: number | null;
  sugarG?: number | null;
  saturatedFatG?: number | null;
  sodiumMg?: number | null;
}

export interface FoodNutritionSnapshot {
  foodId?: number | null;
  slug?: string | null;
  name?: string | null;
  brand?: string | null;
  category?: string | null;
  nutritionBasis?: NutritionBasis | null;
  referenceUnit?: ReferenceUnit | null;
  servingAmount?: number | null;
  nutrientsPerReference?: {
    calories?: number | null;
    proteinG?: number | null;
    carbohydratesG?: number | null;
    fatG?: number | null;
    fiberG?: number | null;
    sugarG?: number | null;
    saturatedFatG?: number | null;
    sodiumMg?: number | null;
  };
  sourceType?: FoodSourceType | null;
  externalProvider?: string | null;
  externalId?: string | null;
  externalSourceUrl?: string | null;
  sourceMealItemId?: number | null;
  [key: string]: unknown;
}

export interface FoodEntryDto {
  id: number;
  mealLogId: number;
  foodId?: number | null;
  foodName: string;
  quantity: number;
  unit: string;
  originalQuantity?: number | null;
  originalUnit?: string | null;
  nutritionBasis: NutritionBasis;
  calories?: number | null;
  proteinG?: number | null;
  carbohydratesG?: number | null;
  fatG?: number | null;
  fiberG?: number | null;
  sugarG?: number | null;
  saturatedFatG?: number | null;
  sodiumMg?: number | null;
  nutritionSnapshot: FoodNutritionSnapshot;
  sourceMealItemId?: number | null;
  createdAt?: string;
  updatedAt?: string;
  version?: number;
}

export type FoodEntry = FoodEntryDto;

export interface MealLogDto {
  id: number;
  mealType: MealType;
  mealDate: string;
  mealTime?: string | null;
  notes?: string | null;
  sourceNutritionPlanId?: number | null;
  entries: FoodEntryDto[];
  totals: NutritionTotals;
  createdAt?: string;
  updatedAt?: string;
  version?: number;
}

export type MealLog = MealLogDto;

export interface CreateFoodEntryRequest {
  foodId: number;
  quantity: number;
  unit: string;
}

export interface UpdateFoodEntryRequest {
  quantity: number;
  unit: string;
}

export interface CreateMealRequest {
  mealType: MealType;
  mealDate: string;
  mealTime?: string | null;
  notes?: string | null;
  entries?: CreateFoodEntryRequest[];
}

export interface UpdateMealRequest {
  mealType: MealType;
  mealDate: string;
  mealTime?: string | null;
  notes?: string | null;
}

export interface CaloriesSummaryDto {
  consumed?: number | null;
  target?: number | null;
  remaining?: number | null;
  completionPercentage?: number | null;
}

export interface MacroSummaryDto {
  consumed?: number | null;
  target?: number | null;
}

export interface DailyNutritionSummaryDto {
  date: string;
  timezone: string;
  calories: CaloriesSummaryDto;
  proteinG: MacroSummaryDto;
  carbohydratesG: MacroSummaryDto;
  fatG: MacroSummaryDto;
  fiberG: MacroSummaryDto;
  mealCount: number;
  entryCount: number;
  hasPartialNutritionData: boolean;
}

export interface NutritionHistoryDto {
  date: string;
  mealCount: number;
  entryCount: number;
  calories?: number | null;
  proteinG?: number | null;
  carbohydratesG?: number | null;
  fatG?: number | null;
  fiberG?: number | null;
  hasPartialNutritionData: boolean;
}

export interface NutritionGoalDto {
  id?: number;
  dailyCalories?: number | null;
  proteinGoal?: number | null;
  carbohydrateGoal?: number | null;
  fatGoal?: number | null;
  fiberGoal?: number | null;
  effectiveFrom?: string | null;
  active?: boolean | null;
  version?: number;
}

export interface UpdateNutritionGoalRequest {
  dailyCalories?: number | null;
  proteinGoal?: number | null;
  carbohydrateGoal?: number | null;
  fatGoal?: number | null;
  fiberGoal?: number | null;
  effectiveFrom?: string | null;
}

export interface RecommendationEntry {
  mealItemId: number;
  foodId: number;
  quantity: number;
  unit: string;
}

export interface MealFromRecommendationRequest {
  confirmed: boolean;
  recommendationId?: number;
  planId?: number;
  mealDate: string;
  mealType: MealType;
  mealTime?: string | null;
  notes?: string | null;
  entries: RecommendationEntry[];
}
