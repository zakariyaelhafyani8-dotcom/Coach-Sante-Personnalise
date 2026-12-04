# 🏋️ IronPulse - Gym & Muscle Growth Tracker Web Application

A full-stack fitness and gym progression web application built with **Angular (v21 standalone components)** and **Spring Boot 3.3 (Java 17)**.

IronPulse enables gym athletes to record their workouts, monitor progressive overload across exercises and muscle groups, view dual-axis progression graphs (weight, reps, volume, and estimated 1-Rep Max) for any time window (week, month, 90 days, all-time), explore a comprehensive exercise database categorized by muscle groups, and manage their personal fitness measurements and targets.

---

## 🌟 Key Features

1. **User Authentication & Athlete Profile**:
   - Secure stateless authentication using **JWT (JSON Web Tokens)** and **Spring Security 6**.
   - Athlete physical measurements: Age, Gender, Height, Weight, Target Weight, Fitness Goal (Hypertrophy, Strength, Fat Loss), and Experience Level.
   - Real-time **BMI calculation**, body composition category, target daily protein recommendations (2g/kg), and maintenance calorie estimates.

2. **Growth Analytics & Interactive Graphs (Week & Month)**:
   - **Time Filters**: Filter data by **Week (7 Days)**, **Month (30 Days)**, **90 Days**, or **All Time**.
   - **Muscle Group Filters**: Filter by Chest, Back, Legs, Shoulders, Biceps, Triceps, Core, Calves, or All Muscles.
   - **Dual-Axis Chart.js Visualizations**:
     - *Chart 1*: Max Weight Lifted (kg) & Estimated 1-Rep Max (1RM calculated via Epley formula) progression curves.
     - *Chart 2*: Total Repetitions & Cumulative Tonnage Volume ($Weight \times Reps$) over time.
     - *Chart 3*: Muscle Volume Distribution (doughnut chart displaying balance across muscle groups).
   - **Personal Records (PRs)**: Badges highlighting heaviest weight lifted, reps at PR, and single-session peak volume for each exercise.

3. **Exercise Library (30+ Built-in Exercises)**:
   - Filterable catalog organized by muscle groups: Chest, Back, Legs, Shoulders, Biceps, Triceps, Core, and Calves.
   - Full technique instructions, target muscles (primary and secondary), equipment badges (Barbell, Dumbbell, Cable, Machine, Bodyweight).
   - Ability to create and save custom exercises.
   - 1-click "Log in Workout" quick-action.

4. **Food Tracking Phase 4**:
   - `/nutrition/tracking`, `/nutrition/tracking/journal`, `/nutrition/tracking/history`, `/nutrition/tracking/goals`, `/nutrition/tracking/meals/:mealId`.
   - Daily nutrition summary, calories/macros, meals, entries, quantities/units, goals, Chart.js history.
   - Reuse Food Catalog, recommendation conversion only `confirmed=true`, no frontend calculations, no FastAPI direct.

5. **Workout Logging & Journal**:
   - Create, view, and delete training sessions.
   - Add exercises and multiple sets per exercise.
   - Track **Weight (kg)**, **Reps**, **RPE**, and flag Warmup sets.
   - **Live real-time calculations**: Auto-computes working sets, total reps, and total workout volume (kg) as values are typed.

6. **Unified Health Dashboard Phase 6**: `/dashboard`, `/workout-dashboard`, `features/health-dashboard`, `HealthDashboardService`, `/api/health-dashboard`, `TODAY/LAST_7_DAYS/LAST_30_DAYS/LAST_90_DAYS/CUSTOM`, timezone, null/partial, Chart.js.
7. **Preloaded Demo Data**:
   - Includes demo user **`alex@fitness.com`** with password **`password123`**, pre-seeded with **4+ weeks of realistic progressive overload workout history** across Chest, Back, Legs, Shoulders, and Arms, enabling immediate preview of weekly and monthly charts.
   - `DataInitializer` seeds the exercise library, demo user and workout history. `DemoDataSeeder` fills every other feature so the whole app can be explored immediately:
     - 24 food-catalog items and a 3-day nutrition plan with generated meals
     - 10 days of meal logs/food entries, plus nutrition and body/sport goals
     - 8 weeks of body progress, 14 days of sleep and daily activity, and a lifestyle analysis
     - Notifications, a saved PPL workout plan, a structured program with feedback, recommendation history and an AI coach conversation
   - All seeding is idempotent and controlled by `SEED_DEMO_ENABLED` (default `true`; disabled in tests).

---

## 🏗️ Architecture & Technology Stack

```
gym-tracker/
├── backend/                  # Spring Boot 3.3 Application
│   ├── src/main/java/com/gymtracker/
│   │   ├── config/           # DataInitializer, WebConfig
│   │   ├── controller/       # Auth, User, Exercise, Workout, Analytics REST APIs
│   │   ├── dto/              # Request / Response DTOs
│   │   ├── model/            # JPA Entities (User, Exercise, WorkoutSession, ExerciseSet...)
│   │   ├── repository/       # Spring Data JPA Repositories with JPQL queries
│   │   ├── security/         # Spring Security 6, JWT Filter, JwtUtils
│   │   └── service/          # Business logic & progressive overload calculations
│   ├── src/main/resources/   # application.yml
│   └── pom.xml
│
├── frontend/                 # Angular 21 Application
│   ├── src/app/
│   │   ├── components/       # Standalone components (Navbar, Login, Register, Dashboard, Analytics, Workouts, Exercises, Profile)
│   │   ├── guards/           # AuthGuard route protection
│   │   ├── models/           # TypeScript interfaces
│   │   └── services/         # AuthService, AuthInterceptor, AnalyticsService, ExerciseService, WorkoutService, ProfileService
│   ├── src/styles.css        # Athletic Dark Theme with responsive styling
│   └── package.json
│
├── start-all.sh              # Start both backend and frontend concurrently
├── start-backend.sh          # Start Spring Boot backend only
└── start-frontend.sh         # Start Angular frontend only
```

---

## 🚀 How to Run the Application

### Prerequisites
- **Java 17+** (`openjdk 17`)
- **Node.js 18+** & **npm**
- **Apache Maven 3.8+**

### Option 1: Run Both with a Single Command
From the project directory (`/home/zakariyaelhafyani/.gemini/antigravity/scratch/gym-tracker`):
```bash
./start-all.sh
```

### Option 2: Run Separately

**1. Start Backend (Spring Boot):**
```bash
cd backend
mvn spring-boot:run
```
*Backend runs on: `http://localhost:8080`*
*H2 Database Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/gymdb`, User: `sa`, Password: empty)*

**2. Start Frontend (Angular):**
```bash
cd frontend
npm start
```
*Frontend runs on: `http://localhost:4200`*

---

## 🔑 Login Credentials

You can register a new account with your own body metrics or log in with the preloaded demo account:
- **Email**: `alex@fitness.com`
- **Password**: `password123`
*(Or click the 1-click **"Instant Demo"** button on the login screen).*

---

## 📡 REST API Summary

| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register user with initial physical profile | No |
| `POST` | `/api/auth/login` | Authenticate user & return JWT token | No |
| `GET` | `/api/user/profile` | Retrieve current user profile & BMI | Yes |
| `PUT` | `/api/user/profile` | Update physical info & targets | Yes |
| `GET` | `/api/exercises` | List exercises (optional `muscleGroup`, `search`) | Yes |
| `POST` | `/api/exercises` | Create a custom exercise | Yes |
| `GET` | `/api/workouts` | Get all workout sessions for current user | Yes |
| `POST` | `/api/workouts` | Log a new workout session with sets/reps | Yes |
| `DELETE` | `/api/workouts/{id}` | Delete a workout session | Yes |
| `GET` | `/api/analytics` | Fetch growth timeline, stats, and PRs (`period=WEEK\|MONTH`, `muscleGroup`) | Yes |
