# Frontend

This project was generated using [Angular CLI](https://github.com/angular/angular-cli) version 21.2.16.

## Development server

To start a local development server, run:

```bash
ng serve
```

Once the server is running, open your browser and navigate to `http://localhost:4200/`. The application will automatically reload whenever you modify any of the source files.

## Code scaffolding

Angular CLI includes powerful code scaffolding tools. To generate a new component, run:

```bash
ng generate component component-name
```

For a complete list of available schematics (such as `components`, `directives`, or `pipes`), run:

```bash
ng generate --help
```

## Building

To build the project run:

```bash
ng build
```

This will compile your project and store the build artifacts in the `dist/` directory. By default, the production build optimizes your application for performance and speed.

## Running unit tests

To execute unit tests with the [Vitest](https://vitest.dev/) test runner, use the following command:

```bash
ng test
```

### Unified Health Dashboard Phase 6
`/dashboard` = `HealthDashboardComponent`, `/workout-dashboard` = existing `DashboardComponent`. `features/health-dashboard`. `HealthDashboardService` `/api/health-dashboard/{overview,nutrition,workouts,body-progress,goals,adherence,trends,insights}`. `HealthPeriod`,`HealthPeriodType`,`HealthTrendMetric`, Phase5 DTO. `TODAY/LAST_7_DAYS/LAST_30_DAYS/LAST_90_DAYS/CUSTOM`, local `ZoneId`, no UTC shift. No frontend business calculation, no invented data, `null`, partial, independent errors. Chart.js `HealthTrendChartComponent`, destruction. `/nutrition`,`/nutrition/foods`,`/nutrition/tracking*`,`/progress`,`/workouts`,`/programs`,`/workout-plans`. No Spring/FastAPI/PostgreSQL changes in Phase 6.
### Food Tracking Phase 4
Routes auth `/nutrition/tracking`, `/nutrition/tracking/journal`, `/nutrition/tracking/history`, `/nutrition/tracking/goals`, `/nutrition/tracking/meals/:mealId`. `/nutrition`, `/nutrition/foods` intacts.
`FoodTrackingComponent`, `FoodJournalComponent`, `MealFormComponent`, `MealDetailsComponent`, `MealEntryFormComponent`, `MealEntryListComponent`, `FoodSelectorComponent`, `FoodQuantityFormComponent`, `NutritionGoalsComponent`, `NutritionHistoryComponent`, `RecommendationConversionComponent`, `DailyNutritionSummaryComponent`.
Services `FoodTrackingService`, `MealLogService`, `FoodEntryService`, `NutritionGoalService`, `NutritionSummaryService`, `NutritionHistoryService`, `RecommendationConversionService`.
Reuse Phase2 `FoodCatalogService`, `CustomFoodService`, `ExternalFoodService`, `FoodImportService`, `CustomFoodFormComponent`, `FoodSearchComponent`, `FoodDetailsComponent`, `NutritionService`, `authInterceptor`.
No `/api` direct FastAPI/DB, no nutrition math in Angular. Backend DTO `MealLogDto`, `FoodEntryDto`, `DailyNutritionSummaryDto`, `NutritionHistoryDto`, `NutritionGoalDto`. `null`, snapshots, `@Version`, `409`, `timezone`.
`MealItemDto` doesn’t expose `foodId`; explicit `FoodDto` match/reselection for `POST /api/nutrition/meals/from-recommendation` `confirmed=true`.

## Running end-to-end tests

For end-to-end (e2e) testing, run:

```bash
ng e2e
```

Angular CLI does not come with an end-to-end testing framework by default. You can choose one that suits your needs.

## Additional Resources

For more information on using the Angular CLI, including detailed command references, visit the [Angular CLI Overview and Command Reference](https://angular.dev/tools/cli) page.
