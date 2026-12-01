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
  name: string;
  muscleGroup: MuscleGroup;
  secondaryMuscle?: MuscleGroup;
  equipment: Equipment;
  description: string;
  instructions: string;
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
}

export interface MealItem {
  id?: number;
  foodSlug?: string;
  foodName: string;
  category?: string;
  mealType?: string;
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
  meals: MealItem[];
  createdAt?: string;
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
