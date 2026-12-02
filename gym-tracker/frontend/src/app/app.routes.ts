import { Routes } from '@angular/router';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  {
    path: 'login',
    loadComponent: () => import('./components/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'register',
    loadComponent: () => import('./components/register/register.component').then(m => m.RegisterComponent)
  },
  {
    path: 'dashboard',
    canActivate: [authGuard],
    loadComponent: () => import('./features/health-dashboard/components/health-dashboard.component').then(m => m.HealthDashboardComponent)
  },
  {
    path: 'workout-dashboard',
    canActivate: [authGuard],
    loadComponent: () => import('./components/dashboard/dashboard.component').then(m => m.DashboardComponent)
  },
  {
    path: 'analytics',
    canActivate: [authGuard],
    loadComponent: () => import('./components/analytics/analytics.component').then(m => m.AnalyticsComponent)
  },
  {
    path: 'workouts',
    canActivate: [authGuard],
    loadComponent: () => import('./components/workouts/workouts.component').then(m => m.WorkoutsComponent)
  },
  {
    path: 'exercises',
    canActivate: [authGuard],
    loadComponent: () => import('./components/exercises/exercises.component').then(m => m.ExercisesComponent)
  },
  {
    path: 'profile',
    canActivate: [authGuard],
    loadComponent: () => import('./components/profile/profile.component').then(m => m.ProfileComponent)
  },
  {
    path: 'coach',
    canActivate: [authGuard],
    loadComponent: () => import('./components/coach/coach.component').then(m => m.CoachComponent)
  },
  {
    path: 'nutrition',
    canActivate: [authGuard],
    loadComponent: () => import('./components/nutrition/nutrition.component').then(m => m.NutritionComponent)
  },
  {
    path: 'nutrition/foods',
    canActivate: [authGuard],
    loadComponent: () => import('./components/nutrition/food-catalog.component').then(m => m.FoodCatalogComponent)
  },
  {
    path: 'nutrition/tracking',
    canActivate: [authGuard],
    loadComponent: () => import('./components/nutrition/food-tracking.component').then(m => m.FoodTrackingComponent)
  },
  {
    path: 'nutrition/tracking/journal',
    canActivate: [authGuard],
    loadComponent: () => import('./components/nutrition/food-journal.component').then(m => m.FoodJournalComponent)
  },
  {
    path: 'nutrition/tracking/history',
    canActivate: [authGuard],
    loadComponent: () => import('./components/nutrition/nutrition-history.component').then(m => m.NutritionHistoryComponent)
  },
  {
    path: 'nutrition/tracking/goals',
    canActivate: [authGuard],
    loadComponent: () => import('./components/nutrition/nutrition-goals.component').then(m => m.NutritionGoalsComponent)
  },
  {
    path: 'nutrition/tracking/meals/:mealId',
    canActivate: [authGuard],
    loadComponent: () => import('./components/nutrition/meal-details.component').then(m => m.MealDetailsComponent)
  },
  {
    path: 'lifestyle',
    canActivate: [authGuard],
    loadComponent: () => import('./components/lifestyle/lifestyle.component').then(m => m.LifestyleComponent)
  },
  {
    path: 'programs',
    canActivate: [authGuard],
    loadComponent: () => import('./components/programs/programs.component').then(m => m.ProgramsComponent)
  },
  {
    path: 'workout-plans',
    canActivate: [authGuard],
    loadComponent: () => import('./components/workout-plans/workout-plans.component').then(m => m.WorkoutPlansComponent)
  },
  {
    path: 'progress',
    canActivate: [authGuard],
    loadComponent: () => import('./components/progress/progress.component').then(m => m.ProgressComponent)
  },
  {
    path: 'history',
    canActivate: [authGuard],
    loadComponent: () => import('./components/history/history.component').then(m => m.HistoryComponent)
  },
  {
    path: 'settings',
    canActivate: [authGuard],
    loadComponent: () => import('./components/settings/settings.component').then(m => m.SettingsComponent)
  },
  { path: '**', redirectTo: 'dashboard' }
];
