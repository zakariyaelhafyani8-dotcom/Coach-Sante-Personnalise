package com.gymtracker;

import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.dto.RegisterRequest;
import com.gymtracker.foodtracking.FoodEntry;
import com.gymtracker.foodtracking.FoodEntryRepository;
import com.gymtracker.foodtracking.MealLog;
import com.gymtracker.foodtracking.MealLogRepository;
import com.gymtracker.foodtracking.MealType;
import com.gymtracker.model.Exercise;
import com.gymtracker.model.ExerciseSet;
import com.gymtracker.model.MuscleGroup;
import com.gymtracker.model.WorkoutExercise;
import com.gymtracker.model.WorkoutSession;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.NutritionBasis;
import com.gymtracker.progress.ProgressRecord;
import com.gymtracker.progress.ProgressRecordRepository;
import com.gymtracker.repository.ExerciseRepository;
import com.gymtracker.repository.UserRepository;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HealthDashboardIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private FoodItemRepository foodItemRepository;
    @Autowired private MealLogRepository mealLogRepository;
    @Autowired private FoodEntryRepository foodEntryRepository;
    @Autowired private WorkoutSessionRepository workoutSessionRepository;
    @Autowired private ExerciseRepository exerciseRepository;
    @Autowired private ProgressRecordRepository progressRecordRepository;
    @MockBean private AiServiceClient aiServiceClient;

    @Test
    void nutritionWorkoutBodyGoalsAdherenceTrendsInsightsAndIsolation() throws Exception {
        String tokenA = register("health-a@test.com", "Health A");
        String tokenB = register("health-b@test.com", "Health B");
        Long userA = userRepository.findByEmail("health-a@test.com").orElseThrow().getId();
        FoodItem food = foodItemRepository.save(food());
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 7);

        for (int day = 0; day < 7; day++) {
            MealLog meal = new MealLog();
            meal.setUser(userRepository.findById(userA).orElseThrow());
            meal.setMealType(MealType.LUNCH);
            meal.setMealDate(start.plusDays(day));
            meal.setFoodEntries(new java.util.ArrayList<>());
            meal = mealLogRepository.save(meal);
            if (day == 0 || day == 6) {
                FoodEntry entry = new FoodEntry();
                entry.setMealLog(meal);
                entry.setFoodItem(food);
                entry.setFoodNameSnapshot("Chicken");
                entry.setQuantity(BigDecimal.valueOf(150));
                entry.setUnit("g");
                entry.setOriginalQuantity(BigDecimal.valueOf(150));
                entry.setOriginalUnit("g");
                entry.setNutritionBasis(NutritionBasis.PER_100_G);
                entry.setCalories(BigDecimal.valueOf(247.5));
                entry.setProteinG(BigDecimal.valueOf(46.5));
                entry.setCarbohydratesG(BigDecimal.ZERO);
                entry.setFatG(BigDecimal.valueOf(5.4));
                entry.setFiberG(BigDecimal.ZERO);
                entry.setSugarG(BigDecimal.ZERO);
                entry.setSaturatedFatG(BigDecimal.ZERO);
                entry.setSodiumMg(BigDecimal.ZERO);
                entry.setNutritionSnapshot("{\"nutrientsPerReference\":{\"calories\":165}}");
                foodEntryRepository.save(entry);
            }
            if (day == 2 || day == 4) {
                WorkoutSession session = new WorkoutSession();
                session.setUser(userRepository.findById(userA).orElseThrow());
                session.setSessionDate(start.plusDays(day));
                session.setTitle("Strength");
                session.setDurationMinutes(45);
                WorkoutExercise exercise = new WorkoutExercise();
                exercise.setExercise(exercise(exerciseRepository));
                exercise.setOrderIndex(0);
                ExerciseSet set = new ExerciseSet(1, 80.0, 10);
                exercise.addExerciseSet(set);
                session.addWorkoutExercise(exercise);
                workoutSessionRepository.save(session);
            }
        }
        ProgressRecord progress = new ProgressRecord();
        progress.setUser(userRepository.findById(userA).orElseThrow());
        progress.setRecordDate(start.plusDays(6));
        progress.setWeightKg(79.0);
        progress.setBodyFatPct(18.0);
        progressRecordRepository.save(progress);

        String period = "?from=" + start + "&to=" + end + "&period=CUSTOM&timezone=Europe/Paris";
        mockMvc.perform(get("/api/health-dashboard/nutrition" + period).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.periodDays").value(7))
                .andExpect(jsonPath("$.mealCount").value(7))
                .andExpect(jsonPath("$.entryCount").value(2))
                .andExpect(jsonPath("$.daysWithConsumption").value(2))
                .andExpect(jsonPath("$.calories").value(495.000000))
                .andExpect(jsonPath("$.averageDailyCaloriesOnRecordedDays").value(247.5))
                .andExpect(jsonPath("$.dailySummaries", hasSize(7)));
        mockMvc.perform(get("/api/health-dashboard/workouts" + period).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSessions").value(2))
                .andExpect(jsonPath("$.totalSets").value(2))
                .andExpect(jsonPath("$.totalReps").value(20))
                .andExpect(jsonPath("$.totalVolumeKg").value(1600.000000))
                .andExpect(jsonPath("$.daysTraining").value(2))
                .andExpect(jsonPath("$.totalDurationMinutes").value(90))
                .andExpect(jsonPath("$.averageDurationMinutes").value(45));
        mockMvc.perform(get("/api/health-dashboard/body-progress" + period).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latestWeightKg").value(79.000000))
                .andExpect(jsonPath("$.measurements", hasSize(5)));
        mockMvc.perform(get("/api/health-dashboard/overview" + period).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nutrition.dataAvailable").value(true))
                .andExpect(jsonPath("$.workouts.dataAvailable").value(true))
                .andExpect(jsonPath("$.bodyProgress.dataAvailable").value(true))
                .andExpect(jsonPath("$.availability").exists());
        mockMvc.perform(get("/api/health-dashboard/trends" + period + "&metrics=CALORIES,WORKOUTS,WEIGHT").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trends", hasSize(3)))
                .andExpect(jsonPath("$.trends[0].points", hasSize(7)));
        mockMvc.perform(get("/api/health-dashboard/insights" + period).header("Authorization", "Bearer " + tokenA)).andExpect(status().isOk()).andExpect(jsonPath("$.insights", not(empty())));

        mockMvc.perform(get("/api/health-dashboard/nutrition" + period).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mealCount").value(0)).andExpect(jsonPath("$.dataAvailable").value(false));
        mockMvc.perform(get("/api/health-dashboard/nutrition" + period)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/health-dashboard/trends" + period + "&metrics=nope").header("Authorization", "Bearer " + tokenA)).andExpect(status().isBadRequest());
    }

    private String register(String email, String name) throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setEmail(email); request.setPassword("secret123"); request.setFullName(name); request.setFitnessGoal("MAINTENANCE");
        String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(request);
        String response = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("token").asText();
    }

    private FoodItem food() { FoodItem food = new FoodItem(); food.setSlug("health-chicken"); food.setName("Chicken"); food.setKcal(165.0); food.setProteinG(31.0); food.setCarbsG(0.0); food.setFatG(3.6); food.setFiberG(0.0); food.setSugarG(0.0); food.setSatFatG(0.0); food.setSodiumMg(0.0); food.setNutritionBasis(NutritionBasis.PER_100_G); return food; }
    private Exercise exercise(ExerciseRepository repository) { return repository.findAll().stream().findFirst().orElseGet(() -> { Exercise exercise = new Exercise(); exercise.setName("Squat"); exercise.setMuscleGroup(MuscleGroup.LEGS); exercise.setEquipment(com.gymtracker.model.Equipment.BARBELL); return repository.save(exercise); }); }
}
