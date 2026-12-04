package com.gymtracker.config;

import com.gymtracker.ai.ChatMessage;
import com.gymtracker.ai.ChatMessageRepository;
import com.gymtracker.foodtracking.FoodEntry;
import com.gymtracker.foodtracking.MealLog;
import com.gymtracker.foodtracking.MealLogRepository;
import com.gymtracker.foodtracking.MealType;
import com.gymtracker.history.RecommendationHistory;
import com.gymtracker.history.RecommendationHistoryRepository;
import com.gymtracker.lifestyle.DailyActivity;
import com.gymtracker.lifestyle.DailyActivityRepository;
import com.gymtracker.lifestyle.LifestyleRecord;
import com.gymtracker.lifestyle.LifestyleRecordRepository;
import com.gymtracker.lifestyle.SleepRecord;
import com.gymtracker.lifestyle.SleepRecordRepository;
import com.gymtracker.model.User;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.MealItem;
import com.gymtracker.nutrition.NutritionBasis;
import com.gymtracker.nutrition.NutritionPlan;
import com.gymtracker.nutrition.NutritionPlanRepository;
import com.gymtracker.notification.Notification;
import com.gymtracker.notification.NotificationRepository;
import com.gymtracker.profile.UserGoal;
import com.gymtracker.profile.UserGoalRepository;
import com.gymtracker.program.ProgramDayExercise;
import com.gymtracker.program.ProgramFeedback;
import com.gymtracker.program.ProgramFeedbackRepository;
import com.gymtracker.program.ProgramVersion;
import com.gymtracker.program.WorkoutDay;
import com.gymtracker.program.WorkoutProgram;
import com.gymtracker.program.WorkoutProgramRepository;
import com.gymtracker.progress.ProgressRecord;
import com.gymtracker.progress.ProgressRecordRepository;
import com.gymtracker.repository.ExerciseRepository;
import com.gymtracker.repository.UserRepository;
import com.gymtracker.workoutplan.WorkoutPlan;
import com.gymtracker.workoutplan.WorkoutPlanExercise;
import com.gymtracker.workoutplan.WorkoutPlanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Seeds a complete set of fake demo data for every feature of the application
 * (workout history is seeded by {@link DataInitializer}). This makes it possible
 * to log in with the demo account and explore nutrition, food tracking, progress,
 * lifestyle, goals, notifications, workout plans, programs, history and AI chat
 * without having to create data manually.
 */
@Component
@Order(2)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private static final String DEMO_EMAIL = "alex@fitness.com";

    private final UserRepository userRepository;
    private final FoodItemRepository foodItemRepository;
    private final NutritionPlanRepository nutritionPlanRepository;
    private final MealLogRepository mealLogRepository;
    private final UserGoalRepository userGoalRepository;
    private final ProgressRecordRepository progressRecordRepository;
    private final SleepRecordRepository sleepRecordRepository;
    private final DailyActivityRepository dailyActivityRepository;
    private final LifestyleRecordRepository lifestyleRecordRepository;
    private final NotificationRepository notificationRepository;
    private final WorkoutPlanRepository workoutPlanRepository;
    private final WorkoutProgramRepository workoutProgramRepository;
    private final ProgramFeedbackRepository programFeedbackRepository;
    private final RecommendationHistoryRepository recommendationHistoryRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ExerciseRepository exerciseRepository;

    @Value("${app.seed.demo-enabled:true}")
    private boolean demoEnabled;

    public DemoDataSeeder(UserRepository userRepository,
                          FoodItemRepository foodItemRepository,
                          NutritionPlanRepository nutritionPlanRepository,
                          MealLogRepository mealLogRepository,
                          UserGoalRepository userGoalRepository,
                          ProgressRecordRepository progressRecordRepository,
                          SleepRecordRepository sleepRecordRepository,
                          DailyActivityRepository dailyActivityRepository,
                          LifestyleRecordRepository lifestyleRecordRepository,
                          NotificationRepository notificationRepository,
                          WorkoutPlanRepository workoutPlanRepository,
                          WorkoutProgramRepository workoutProgramRepository,
                          ProgramFeedbackRepository programFeedbackRepository,
                          RecommendationHistoryRepository recommendationHistoryRepository,
                          ChatMessageRepository chatMessageRepository,
                          ExerciseRepository exerciseRepository) {
        this.userRepository = userRepository;
        this.foodItemRepository = foodItemRepository;
        this.nutritionPlanRepository = nutritionPlanRepository;
        this.mealLogRepository = mealLogRepository;
        this.userGoalRepository = userGoalRepository;
        this.progressRecordRepository = progressRecordRepository;
        this.sleepRecordRepository = sleepRecordRepository;
        this.dailyActivityRepository = dailyActivityRepository;
        this.lifestyleRecordRepository = lifestyleRecordRepository;
        this.notificationRepository = notificationRepository;
        this.workoutPlanRepository = workoutPlanRepository;
        this.workoutProgramRepository = workoutProgramRepository;
        this.programFeedbackRepository = programFeedbackRepository;
        this.recommendationHistoryRepository = recommendationHistoryRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!demoEnabled) {
            return;
        }
        Optional<User> maybeUser = userRepository.findByEmail(DEMO_EMAIL);
        if (maybeUser.isEmpty()) {
            return;
        }
        User user = maybeUser.get();
        Map<String, FoodItem> foods = seedFoodCatalog();
        seedNutritionGoal(user);
        seedHealthGoals(user);
        seedNutritionPlan(user, foods);
        seedFoodTracking(user, foods);
        seedProgress(user);
        seedSleep(user);
        seedDailyActivity(user);
        seedLifestyle(user);
        seedNotifications(user);
        seedWorkoutPlan(user);
        seedProgram(user);
        seedRecommendationHistory(user);
        seedChatMessages(user);
        log.info("Demo data ready for {} (all features seeded)", DEMO_EMAIL);
    }

    // ------------------------------------------------------------------
    // Food catalog
    // ------------------------------------------------------------------

    private Map<String, FoodItem> seedFoodCatalog() {
        Map<String, FoodItem> foods = new LinkedHashMap<>();
        foods.put("chicken-breast", ensureFood("chicken-breast", "Chicken Breast", "PROTEIN",
                "Lean skinless chicken breast, a staple source of high quality protein.",
                165, 31.0, 0.0, 3.6, 0.0, 0.0, 1.0, 74, 29, 256));
        foods.put("salmon", ensureFood("salmon", "Atlantic Salmon", "PROTEIN",
                "Fatty fish rich in omega-3 fatty acids and protein.",
                208, 20.0, 0.0, 13.0, 0.0, 0.0, 3.0, 59, 27, 363));
        foods.put("tuna", ensureFood("tuna", "Canned Tuna", "PROTEIN",
                "Convenient lean protein source for salads and sandwiches.",
                132, 28.0, 0.0, 1.0, 0.0, 0.0, 0.2, 47, 33, 237));
        foods.put("eggs", ensureFood("eggs", "Whole Eggs", "PROTEIN",
                "Complete protein with healthy fats and micronutrients.",
                155, 13.0, 1.1, 11.0, 0.0, 1.1, 3.3, 124, 12, 126));
        foods.put("greek-yogurt", ensureFood("greek-yogurt", "Greek Yogurt", "DAIRY",
                "Thick, high-protein yogurt ideal for breakfast and snacks.",
                59, 10.0, 3.6, 0.4, 0.0, 3.2, 0.2, 36, 11, 141));
        foods.put("cottage-cheese", ensureFood("cottage-cheese", "Cottage Cheese", "DAIRY",
                "Slow-digesting casein protein, great before bed.",
                98, 11.0, 3.4, 4.3, 0.0, 2.7, 1.7, 364, 8, 104));
        foods.put("whey-protein", ensureFood("whey-protein", "Whey Protein", "PROTEIN",
                "Fast-absorbing protein powder for post-workout recovery.",
                400, 80.0, 8.0, 6.0, 0.0, 4.0, 2.0, 300, 30, 500));
        foods.put("tofu", ensureFood("tofu", "Firm Tofu", "PROTEIN",
                "Plant-based protein used in stir fries and bowls.",
                76, 8.0, 1.9, 4.8, 0.8, 0.6, 0.7, 7, 30, 121));
        foods.put("lentils", ensureFood("lentils", "Cooked Lentils", "PROTEIN",
                "Fibre-rich plant protein and slow carbohydrate source.",
                116, 9.0, 20.0, 0.4, 8.0, 1.8, 0.1, 2, 36, 369));
        foods.put("oats", ensureFood("oats", "Rolled Oats", "CARBOHYDRATES",
                "Whole grain oats providing sustained energy and fibre.",
                389, 16.9, 66.3, 6.9, 10.6, 1.0, 1.2, 2, 177, 429));
        foods.put("brown-rice", ensureFood("brown-rice", "Brown Rice (cooked)", "CARBOHYDRATES",
                "Complex carbohydrate staple for fueling training.",
                112, 2.6, 23.5, 0.9, 1.8, 0.4, 0.2, 5, 43, 86));
        foods.put("sweet-potato", ensureFood("sweet-potato", "Sweet Potato", "CARBOHYDRATES",
                "Nutrient-dense root vegetable with slow-release carbs.",
                86, 1.6, 20.0, 0.1, 3.0, 4.2, 0.0, 55, 25, 337));
        foods.put("quinoa", ensureFood("quinoa", "Quinoa (cooked)", "CARBOHYDRATES",
                "Complete plant protein grain rich in fibre.",
                120, 4.4, 21.3, 1.9, 2.8, 0.9, 0.2, 7, 64, 172));
        foods.put("whole-wheat-bread", ensureFood("whole-wheat-bread", "Whole Wheat Bread", "CARBOHYDRATES",
                "Fibre-rich bread for breakfast and sandwiches.",
                247, 13.0, 41.0, 3.4, 6.0, 6.0, 0.7, 400, 82, 254));
        foods.put("banana", ensureFood("banana", "Banana", "FRUITS",
                "Quick carbohydrate and potassium source around workouts.",
                89, 1.1, 22.8, 0.3, 2.6, 12.2, 0.1, 1, 27, 358));
        foods.put("blueberries", ensureFood("blueberries", "Blueberries", "FRUITS",
                "Antioxidant-rich berries for breakfast and snacks.",
                57, 0.7, 14.5, 0.3, 2.4, 10.0, 0.0, 1, 6, 77));
        foods.put("orange", ensureFood("orange", "Orange", "FRUITS",
                "Vitamin C rich citrus fruit.",
                47, 0.9, 11.8, 0.1, 2.4, 9.4, 0.0, 0, 10, 181));
        foods.put("broccoli", ensureFood("broccoli", "Broccoli", "VEGETABLES",
                "Cruciferous vegetable rich in fibre and vitamin K.",
                34, 2.8, 6.6, 0.4, 2.6, 1.7, 0.1, 33, 21, 316));
        foods.put("spinach", ensureFood("spinach", "Spinach", "VEGETABLES",
                "Leafy green loaded with iron, folate and magnesium.",
                23, 2.9, 3.6, 0.4, 2.2, 0.4, 0.1, 79, 79, 558));
        foods.put("avocado", ensureFood("avocado", "Avocado", "FATS",
                "Creamy source of monounsaturated fats and fibre.",
                160, 2.0, 8.5, 14.7, 6.7, 0.7, 2.1, 7, 29, 485));
        foods.put("almonds", ensureFood("almonds", "Almonds", "FATS",
                "Crunchy nuts with healthy fats, protein and vitamin E.",
                579, 21.2, 21.6, 49.9, 12.5, 4.4, 3.8, 1, 270, 733));
        foods.put("peanut-butter", ensureFood("peanut-butter", "Peanut Butter", "FATS",
                "Energy-dense spread with protein and healthy fats.",
                588, 25.1, 20.0, 50.4, 6.0, 9.2, 10.1, 476, 168, 649));
        foods.put("olive-oil", ensureFood("olive-oil", "Olive Oil", "FATS",
                "Heart-healthy fat for cooking and dressings.",
                884, 0.0, 0.0, 100.0, 0.0, 0.0, 13.8, 2, 0, 1));
        foods.put("milk", ensureFood("milk", "Semi-Skimmed Milk", "DAIRY",
                "Balanced source of protein, calcium and carbohydrates.",
                50, 3.3, 4.8, 2.0, 0.0, 4.8, 1.2, 44, 11, 150));
        return foods;
    }

    private FoodItem ensureFood(String slug, String name, String category, String description,
                                double kcal, double protein, double carbs, double fat,
                                double fiber, double sugar, double satFat, double sodium,
                                double magnesium, double potassium) {
        Optional<FoodItem> existing = foodItemRepository.findBySlug(slug);
        if (existing.isPresent()) {
            return existing.get();
        }
        FoodItem food = new FoodItem();
        food.setSlug(slug);
        food.setName(name);
        food.setCategory(category);
        food.setDescription(description);
        food.setServingLabel("100 g");
        food.setServingG(100.0);
        food.setKcal(kcal);
        food.setProteinG(protein);
        food.setCarbsG(carbs);
        food.setFatG(fat);
        food.setFiberG(fiber);
        food.setSugarG(sugar);
        food.setSatFatG(satFat);
        food.setSodiumMg(sodium);
        food.setMagnesiumMg(magnesium);
        food.setPotassiumMg(potassium);
        food.setReferenceUnit("g");
        food.setNutritionBasis(NutritionBasis.PER_100_G);
        food.setSourceType(FoodSourceType.INTERNAL);
        return foodItemRepository.save(food);
    }

    // ------------------------------------------------------------------
    // Goals
    // ------------------------------------------------------------------

    private void seedNutritionGoal(User user) {
        LocalDate today = LocalDate.now();
        boolean exists = userGoalRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .anyMatch(goal -> "NUTRITION".equals(goal.getGoalType()) && Boolean.TRUE.equals(goal.getActive()));
        if (exists) {
            return;
        }
        UserGoal goal = new UserGoal();
        goal.setUser(user);
        goal.setGoalType("NUTRITION");
        goal.setActive(true);
        goal.setEffectiveFrom(today.minusDays(30));
        goal.setDailyCalorieTarget(2900);
        goal.setDailyProteinG(180);
        goal.setDailyCarbohydrateG(d(330));
        goal.setDailyFatG(d(85));
        goal.setDailyFiberG(d(35));
        goal.setNotes("Lean muscle gain nutrition target");
        userGoalRepository.save(goal);
    }

    private void seedHealthGoals(User user) {
        LocalDate today = LocalDate.now();
        boolean exists = userGoalRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .anyMatch(goal -> !"NUTRITION".equals(goal.getGoalType()) && Boolean.TRUE.equals(goal.getActive()));
        if (exists) {
            return;
        }
        UserGoal goal = new UserGoal();
        goal.setUser(user);
        goal.setGoalType("MUSCLE_GAIN");
        goal.setActive(true);
        goal.setEffectiveFrom(today.minusDays(30));
        goal.setTargetWeightKg(85.0);
        goal.setWeeklyWorkoutTarget(4);
        goal.setNotes("Reach 85 kg while training 4 times per week");
        userGoalRepository.save(goal);
    }

    // ------------------------------------------------------------------
    // Nutrition plan (meal recommendations)
    // ------------------------------------------------------------------

    private void seedNutritionPlan(User user, Map<String, FoodItem> foods) {
        if (!nutritionPlanRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).isEmpty()) {
            return;
        }
        NutritionPlan plan = new NutritionPlan();
        plan.setUser(user);
        plan.setTitle("Lean Bulking - 3 Day Rotation");
        plan.setGoal("MUSCLE_GAIN");
        plan.setDiet("BALANCED");
        plan.setDailyCalories(2900);
        plan.setNotes("High protein rotation designed around the demo training split.");
        plan.setPlanType("GENERATED");
        plan.setDaysCount(3);

        addMealItem(plan, foods.get("oats"), 80, "BREAKFAST", 1, "Fiber-rich oats");
        addMealItem(plan, foods.get("greek-yogurt"), 200, "BREAKFAST", 1, "High protein yogurt");
        addMealItem(plan, foods.get("blueberries"), 100, "BREAKFAST", 1, "Antioxidants");
        addMealItem(plan, foods.get("chicken-breast"), 180, "LUNCH", 1, "Lean protein");
        addMealItem(plan, foods.get("brown-rice"), 220, "LUNCH", 1, "Complex carbs");
        addMealItem(plan, foods.get("broccoli"), 150, "LUNCH", 1, "Micronutrients");
        addMealItem(plan, foods.get("salmon"), 150, "DINNER", 1, "Omega-3 fats");
        addMealItem(plan, foods.get("sweet-potato"), 220, "DINNER", 1, "Slow carbs");
        addMealItem(plan, foods.get("spinach"), 120, "DINNER", 1, "Iron and magnesium");

        addMealItem(plan, foods.get("eggs"), 150, "BREAKFAST", 2, "Complete protein");
        addMealItem(plan, foods.get("whole-wheat-bread"), 100, "BREAKFAST", 2, "Whole grains");
        addMealItem(plan, foods.get("tuna"), 150, "LUNCH", 2, "Lean protein");
        addMealItem(plan, foods.get("quinoa"), 220, "LUNCH", 2, "Complete grain");
        addMealItem(plan, foods.get("avocado"), 80, "LUNCH", 2, "Healthy fats");
        addMealItem(plan, foods.get("tofu"), 200, "DINNER", 2, "Plant protein");
        addMealItem(plan, foods.get("lentils"), 200, "DINNER", 2, "Fibre and protein");

        addMealItem(plan, foods.get("whey-protein"), 40, "BREAKFAST", 3, "Fast protein");
        addMealItem(plan, foods.get("banana"), 120, "BREAKFAST", 3, "Pre-workout carbs");
        addMealItem(plan, foods.get("chicken-breast"), 200, "LUNCH", 3, "Lean protein");
        addMealItem(plan, foods.get("sweet-potato"), 250, "LUNCH", 3, "Slow carbs");
        addMealItem(plan, foods.get("almonds"), 30, "SNACK", 3, "Healthy fats");
        addMealItem(plan, foods.get("cottage-cheese"), 200, "DINNER", 3, "Slow protein");
        addMealItem(plan, foods.get("orange"), 150, "DINNER", 3, "Vitamin C");

        nutritionPlanRepository.save(plan);
    }

    private void addMealItem(NutritionPlan plan, FoodItem food, double servings, String mealType,
                             int dayIndex, String reason) {
        if (food == null) {
            return;
        }
        double factor = servings / 100.0;
        MealItem item = new MealItem();
        item.setFoodItem(food);
        item.setFoodSlug(food.getSlug());
        item.setFoodName(food.getName());
        item.setCategory(food.getCategory());
        item.setMealType(mealType);
        item.setDayIndex(dayIndex);
        item.setServings(servings);
        item.setKcal(scaledDouble(food.getKcal(), factor));
        item.setProteinG(scaledDouble(food.getProteinG(), factor));
        item.setCarbsG(scaledDouble(food.getCarbsG(), factor));
        item.setFatG(scaledDouble(food.getFatG(), factor));
        item.setScore(0.9);
        item.setMatchedReason(reason);
        plan.addMealItem(item);
    }

    // ------------------------------------------------------------------
    // Food tracking (meal logs + entries)
    // ------------------------------------------------------------------

    private void seedFoodTracking(User user, Map<String, FoodItem> foods) {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(9);
        if (mealLogRepository.countByUserAndDateRange(user.getId(), start, today) > 0) {
            return;
        }
        for (int i = 9; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            createMealLog(user, date, MealType.BREAKFAST, 8, 0, "Morning fuel",
                    portion(foods.get("oats"), 80),
                    portion(foods.get("greek-yogurt"), 200),
                    portion(foods.get("blueberries"), 100));
            createMealLog(user, date, MealType.LUNCH, 13, 0, "Post-workout lunch",
                    portion(foods.get("chicken-breast"), 180),
                    portion(foods.get("brown-rice"), 220),
                    portion(foods.get("broccoli"), 150));
            createMealLog(user, date, MealType.DINNER, 19, 30, "Recovery dinner",
                    portion(foods.get("salmon"), 150),
                    portion(foods.get("sweet-potato"), 220),
                    portion(foods.get("spinach"), 120));
            if (i % 2 == 0) {
                createMealLog(user, date, MealType.SNACK, 16, 0, "Afternoon snack",
                        portion(foods.get("banana"), 120),
                        portion(foods.get("almonds"), 30));
            }
        }
    }

    private Portion portion(FoodItem food, double grams) {
        return new Portion(food, grams);
    }

    private void createMealLog(User user, LocalDate date, MealType mealType, int hour, int minute,
                               String notes, Portion... portions) {
        MealLog meal = new MealLog();
        meal.setUser(user);
        meal.setMealType(mealType);
        meal.setMealDate(date);
        meal.setMealTime(LocalTime.of(hour, minute));
        meal.setNotes(notes);
        for (Portion portion : portions) {
            if (portion.food() == null) {
                continue;
            }
            meal.addFoodEntry(buildFoodEntry(portion.food(), portion.grams()));
        }
        mealLogRepository.save(meal);
    }

    private FoodEntry buildFoodEntry(FoodItem food, double grams) {
        double factor = grams / 100.0;
        FoodEntry entry = new FoodEntry();
        entry.setFoodItem(food);
        entry.setFoodNameSnapshot(food.getName());
        entry.setQuantity(grams(grams));
        entry.setUnit("g");
        entry.setOriginalQuantity(grams(grams));
        entry.setOriginalUnit("g");
        entry.setNutritionBasis(NutritionBasis.PER_100_G);
        BigDecimal calories = scaled(food.getKcal(), factor);
        BigDecimal protein = scaled(food.getProteinG(), factor);
        BigDecimal carbs = scaled(food.getCarbsG(), factor);
        BigDecimal fat = scaled(food.getFatG(), factor);
        BigDecimal fiber = scaled(food.getFiberG(), factor);
        BigDecimal sugar = scaled(food.getSugarG(), factor);
        BigDecimal satFat = scaled(food.getSatFatG(), factor);
        BigDecimal sodium = scaled(food.getSodiumMg(), factor);
        entry.setCalories(calories);
        entry.setProteinG(protein);
        entry.setCarbohydratesG(carbs);
        entry.setFatG(fat);
        entry.setFiberG(fiber);
        entry.setSugarG(sugar);
        entry.setSaturatedFatG(satFat);
        entry.setSodiumMg(sodium);
        entry.setNutritionSnapshot(snapshot(food, grams));
        return entry;
    }

    private String snapshot(FoodItem food, double grams) {
        return "{" +
                "\"foodId\":" + food.getId() + "," +
                "\"slug\":\"" + food.getSlug() + "\"," +
                "\"name\":\"" + food.getName() + "\"," +
                "\"quantity\":" + grams(grams).toPlainString() + "," +
                "\"unit\":\"g\"," +
                "\"nutritionBasis\":\"PER_100_G\"," +
                "\"nutrientsPerReference\":{" +
                "\"calories\":" + num(food.getKcal()) + "," +
                "\"proteinG\":" + num(food.getProteinG()) + "," +
                "\"carbohydratesG\":" + num(food.getCarbsG()) + "," +
                "\"fatG\":" + num(food.getFatG()) + "," +
                "\"fiberG\":" + num(food.getFiberG()) + "," +
                "\"sugarG\":" + num(food.getSugarG()) + "," +
                "\"saturatedFatG\":" + num(food.getSatFatG()) + "," +
                "\"sodiumMg\":" + num(food.getSodiumMg()) +
                "}}";
    }

    // ------------------------------------------------------------------
    // Body progress
    // ------------------------------------------------------------------

    private void seedProgress(User user) {
        if (!progressRecordRepository.findByUserIdOrderByRecordDateDescCreatedAtDesc(user.getId()).isEmpty()) {
            return;
        }
        LocalDate today = LocalDate.now();
        double[] weights = {78.0, 78.4, 78.9, 79.5, 80.1, 80.8, 81.4, 82.0, 82.5};
        double[] bodyFat = {19.5, 19.0, 18.6, 18.1, 17.6, 17.1, 16.6, 16.1, 15.7};
        double[] waist = {84.0, 83.5, 83.0, 82.4, 81.8, 81.2, 80.7, 80.2, 79.8};
        double[] chest = {101.0, 101.4, 101.8, 102.2, 102.7, 103.1, 103.5, 103.9, 104.2};
        double[] arm = {34.5, 34.7, 34.9, 35.1, 35.3, 35.5, 35.7, 35.9, 36.1};
        String[] notes = {
                "Baseline measurement",
                "Feeling stronger",
                "Consistent training",
                "Clothes fitting better",
                "Halfway through the mesocycle",
                "New bench press PR",
                "Recovery week",
                "Pushing heavy sets",
                "Current measurements"
        };
        for (int i = 0; i < weights.length; i++) {
            ProgressRecord record = new ProgressRecord();
            record.setUser(user);
            record.setRecordDate(today.minusWeeks(weights.length - 1 - i));
            record.setWeightKg(weights[i]);
            record.setBodyFatPct(bodyFat[i]);
            record.setWaistCm(waist[i]);
            record.setChestCm(chest[i]);
            record.setArmCm(arm[i]);
            record.setNotes(notes[i]);
            progressRecordRepository.save(record);
        }
    }

    // ------------------------------------------------------------------
    // Lifestyle
    // ------------------------------------------------------------------

    private void seedSleep(User user) {
        if (!sleepRecordRepository.findByUserIdOrderByRecordDateDescCreatedAtDesc(user.getId()).isEmpty()) {
            return;
        }
        LocalDate today = LocalDate.now();
        double[] durations = {7.5, 8.0, 6.8, 7.2, 8.2, 7.9, 6.5, 7.6, 8.1, 7.3, 7.8, 8.3, 7.1, 7.7};
        int[] quality = {8, 9, 7, 8, 9, 8, 6, 8, 9, 7, 8, 9, 7, 8};
        for (int i = 0; i < durations.length; i++) {
            SleepRecord record = new SleepRecord();
            record.setUser(user);
            record.setRecordDate(today.minusDays(durations.length - 1 - i));
            record.setDurationHours(durations[i]);
            record.setQualityScore(quality[i]);
            if (i == 6) {
                record.setSleepDisorder("MILD_INSOMNIA");
                record.setNotes("Woke up several times during the night");
            } else if (i == durations.length - 1) {
                record.setNotes("Best sleep of the week");
            }
            sleepRecordRepository.save(record);
        }
    }

    private void seedDailyActivity(User user) {
        if (!dailyActivityRepository.findByUserIdOrderByActivityDateDescCreatedAtDesc(user.getId()).isEmpty()) {
            return;
        }
        LocalDate today = LocalDate.now();
        int[] steps = {8200, 10400, 6900, 9100, 12500, 7600, 5400, 8800, 11200, 9700, 8300, 10100, 7200, 9600};
        int[] activeMinutes = {45, 65, 30, 50, 80, 40, 20, 55, 70, 50, 45, 60, 35, 55};
        int[] caloriesBurned = {380, 520, 300, 420, 610, 350, 250, 460, 560, 430, 390, 500, 320, 440};
        int[] restingHr = {64, 63, 66, 64, 62, 63, 68, 64, 62, 63, 64, 62, 65, 63};
        int[] stress = {3, 2, 5, 4, 2, 3, 6, 3, 2, 4, 3, 2, 5, 3};
        for (int i = 0; i < steps.length; i++) {
            DailyActivity activity = new DailyActivity();
            activity.setUser(user);
            activity.setActivityDate(today.minusDays(steps.length - 1 - i));
            activity.setSteps(steps[i]);
            activity.setActiveMinutes(activeMinutes[i]);
            activity.setCaloriesBurned(caloriesBurned[i]);
            activity.setRestingHeartRate(restingHr[i]);
            activity.setStressLevel(stress[i]);
            dailyActivityRepository.save(activity);
        }
    }

    private void seedLifestyle(User user) {
        if (lifestyleRecordRepository.findFirstByUserIdOrderByRecordedDateDescCreatedAtDesc(user.getId()).isPresent()) {
            return;
        }
        LifestyleRecord record = new LifestyleRecord();
        record.setUser(user);
        record.setRecordedDate(LocalDate.now());
        record.setAge(26);
        record.setSleepDuration(7.7);
        record.setQualityOfSleep(8);
        record.setPhysicalActivityLevel(4);
        record.setStressLevel(3);
        record.setHeartRate(63);
        record.setDailySteps(9600);
        record.setClusterId(2);
        record.setClusterLabel("Active & Balanced");
        record.setFitScore(82.5);
        record.setDistance(0.42);
        record.setTraitsJson("[\"Consistent training\",\"Good sleep hygiene\",\"High daily step count\"]");
        record.setStrengthsJson("[\"Strong adherence\",\"Balanced macros\",\"Low resting heart rate\"]");
        record.setRisksJson("[\"Occasional poor sleep on high stress days\"]");
        record.setAdviceJson("[\"Keep protein above 160 g per day\",\"Add one mobility session per week\",\"Aim for 8 h sleep after leg day\"]");
        lifestyleRecordRepository.save(record);
    }

    // ------------------------------------------------------------------
    // Notifications
    // ------------------------------------------------------------------

    private void seedNotifications(User user) {
        if (!notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).isEmpty()) {
            return;
        }
        notification(user, "New personal record!", "You benched 92.5 kg x 4. Great progress on your chest strength.", "WORKOUT", false);
        notification(user, "Nutrition target reached", "You hit 180 g of protein yesterday. Keep it up!", "NUTRITION", false);
        notification(user, "Sleep reminder", "Your average sleep is 7.4 h this week. Aim for 8 h to improve recovery.", "LIFESTYLE", true);
        notification(user, "Program check-in", "You are 3 weeks into your Push/Pull/Legs mesocycle. Time to reassess.", "SYSTEM", false);
        notification(user, "Progress logged", "Your weight increased to 82.5 kg while body fat decreased.", "SYSTEM", true);
    }

    private void notification(User user, String title, String message, String category, boolean read) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setCategory(category);
        notification.setIsRead(read);
        notificationRepository.save(notification);
    }

    // ------------------------------------------------------------------
    // Workout plan (manual, saved plan)
    // ------------------------------------------------------------------

    private void seedWorkoutPlan(User user) {
        if (!workoutPlanRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).isEmpty()) {
            return;
        }
        WorkoutPlan plan = new WorkoutPlan();
        plan.setUser(user);
        plan.setTitle("Push / Pull / Legs - 3 Day Split");
        plan.setDescription("Classic PPL split focused on hypertrophy and progressive overload.");
        plan.setGoal("MUSCLE_GAIN");
        plan.setDifficultyLevel("INTERMEDIATE");
        plan.setDurationMinutes(65);
        plan.setFrequencyPerWeek(3);
        plan.setSource("MANUAL");

        addPlanExercise(plan, "Barbell Bench Press", 0, 4, "6-10", 120);
        addPlanExercise(plan, "Incline Dumbbell Press", 1, 3, "8-12", 90);
        addPlanExercise(plan, "Overhead Barbell Press", 2, 3, "6-10", 120);
        addPlanExercise(plan, "Dumbbell Lateral Raise", 3, 3, "12-15", 60);
        addPlanExercise(plan, "Tricep Rope Pushdown", 4, 3, "10-15", 60);

        workoutPlanRepository.save(plan);
    }

    private void addPlanExercise(WorkoutPlan plan, String exerciseName, int order, int sets, String reps, int rest) {
        WorkoutPlanExercise item = new WorkoutPlanExercise();
        exerciseRepository.findFirstByNameIgnoreCase(exerciseName).ifPresent(item::setExercise);
        item.setExerciseName(exerciseName);
        item.setOrderIndex(order);
        item.setTargetSets(sets);
        item.setTargetReps(reps);
        item.setRestSeconds(rest);
        plan.addExercise(item);
    }

    // ------------------------------------------------------------------
    // Structured workout program + feedback
    // ------------------------------------------------------------------

    private void seedProgram(User user) {
        if (!workoutProgramRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).isEmpty()) {
            return;
        }
        LocalDate today = LocalDate.now();
        WorkoutProgram program = new WorkoutProgram();
        program.setUser(user);
        program.setTitle("Demo Push/Pull/Legs Mesocycle");
        program.setGoal("MUSCLE_GAIN");
        program.setExperienceLevel("INTERMEDIATE");
        program.setSplit("PPL");
        program.setDaysPerWeek(3);
        program.setWeeks(4);
        program.setStatus("ACTIVE");
        program.setSource("AI_GENERATED");
        program.setCurrentVersionNumber(1);
        program.setGeneratorVersion("demo-seed-1.0");
        program.setSeed(20261203L);
        program.setStartDate(today.minusDays(21));
        program.setGenerationConstraintsJson("{\"daysPerWeek\":3,\"sessionDurationMinutes\":65,\"equipmentAvailable\":[\"barbell\",\"dumbbell\",\"cable\",\"machine\"]}");

        ProgramVersion version = new ProgramVersion();
        version.setVersionNumber(1);
        version.setOrigin("AI_GENERATED");
        version.setGeneratorVersion("demo-seed-1.0");
        version.setSeed(20261203L);
        version.setProgressionType("double_progression");
        version.setDeloadWeek(4);
        version.setWeeklyLoadIncrementPct(2.5);
        version.setWeeklySetIncrement(1);
        version.setReassessment("Reassess after 4 weeks based on difficulty and completion feedback");
        version.setWeeklyVolumeJson("{\"chest\":12,\"back\":12,\"shoulders\":9,\"legs\":15,\"triceps\":6,\"biceps\":6}");
        version.setAssumptionsJson("[\"User can train 3 days per week\",\"Full gym access\",\"Intermediate experience\"]");
        version.setNotes("Initial demo mesocycle");

        addProgramDay(version, 0, "Push", "Chest, Shoulders, Triceps", 65, new ProgramExerciseSpec[]{
                new ProgramExerciseSpec("Barbell Bench Press", "chest", "triceps", "barbell", true, 4, 6, 10, 120),
                new ProgramExerciseSpec("Incline Dumbbell Press", "chest", "shoulders", "dumbbell", true, 3, 8, 12, 90),
                new ProgramExerciseSpec("Overhead Barbell Press", "shoulders", "triceps", "barbell", true, 3, 6, 10, 120),
                new ProgramExerciseSpec("Dumbbell Lateral Raise", "shoulders", null, "dumbbell", false, 3, 12, 15, 60),
                new ProgramExerciseSpec("Tricep Rope Pushdown", "triceps", null, "cable", false, 3, 10, 15, 60)
        });
        addProgramDay(version, 1, "Pull", "Back, Biceps", 65, new ProgramExerciseSpec[]{
                new ProgramExerciseSpec("Conventional Deadlift", "back", "legs", "barbell", true, 4, 4, 6, 180),
                new ProgramExerciseSpec("Lat Pulldown", "back", "biceps", "cable", true, 3, 8, 12, 90),
                new ProgramExerciseSpec("Barbell Bent-Over Row", "back", "biceps", "barbell", true, 3, 8, 10, 90),
                new ProgramExerciseSpec("Face Pulls", "back", "shoulders", "cable", false, 3, 12, 15, 60),
                new ProgramExerciseSpec("Barbell Bicep Curl", "biceps", null, "barbell", false, 3, 10, 12, 60)
        });
        addProgramDay(version, 2, "Legs", "Quads, Hamstrings, Calves", 70, new ProgramExerciseSpec[]{
                new ProgramExerciseSpec("Barbell Back Squat", "legs", "core", "barbell", true, 4, 6, 10, 150),
                new ProgramExerciseSpec("Romanian Deadlift (RDL)", "legs", "back", "barbell", true, 3, 8, 10, 120),
                new ProgramExerciseSpec("Leg Press", "legs", null, "machine", true, 3, 10, 15, 90),
                new ProgramExerciseSpec("Lying Leg Curl", "legs", null, "machine", false, 3, 10, 15, 60),
                new ProgramExerciseSpec("Standing Calf Raises", "calves", null, "machine", false, 4, 12, 20, 60)
        });

        program.addVersion(version);
        WorkoutProgram saved = workoutProgramRepository.save(program);

        ProgramVersion currentVersion = saved.getVersions().get(0);
        programFeedback(saved, currentVersion, 0, 0, 7, 1, 100, "Push day felt solid");
        programFeedback(saved, currentVersion, 1, 1, 8, 2, 90, "Deadlifts were heavy but manageable");
        programFeedback(saved, currentVersion, 2, 2, 6, 1, 100, "Legs recovered quickly");
    }

    private void addProgramDay(ProgramVersion version, int index, String name, String focus, int duration,
                               ProgramExerciseSpec[] exercises) {
        WorkoutDay day = new WorkoutDay();
        day.setDayIndex(index);
        day.setName(name);
        day.setFocusMuscles(focus);
        day.setEstimatedDurationMinutes(duration);
        int order = 0;
        for (ProgramExerciseSpec spec : exercises) {
            ProgramDayExercise exercise = new ProgramDayExercise();
            exerciseRepository.findFirstByNameIgnoreCase(spec.name()).ifPresent(exercise::setExercise);
            exercise.setExerciseName(spec.name());
            exercise.setPrimaryMuscles(spec.primary());
            exercise.setSecondaryMuscles(spec.secondary());
            exercise.setEquipment(spec.equipment());
            exercise.setIsCompound(spec.compound());
            exercise.setOrderIndex(order++);
            exercise.setSets(spec.sets());
            exercise.setRepsMin(spec.repsMin());
            exercise.setRepsMax(spec.repsMax());
            exercise.setRir(2);
            exercise.setRestSeconds(spec.rest());
            exercise.setProgressionNote("Add reps before increasing load");
            day.addExercise(exercise);
        }
        version.addDay(day);
    }

    private void programFeedback(WorkoutProgram program, ProgramVersion version, int week, int day,
                                 int difficulty, int pain, int completion, String notes) {
        ProgramFeedback feedback = new ProgramFeedback();
        feedback.setUser(program.getUser());
        feedback.setProgram(program);
        feedback.setProgramVersion(version);
        feedback.setWeekIndex(week);
        feedback.setDayIndex(day);
        feedback.setDifficulty(difficulty);
        feedback.setPainLevel(pain);
        feedback.setCompletionPct(completion);
        feedback.setNotes(notes);
        programFeedbackRepository.save(feedback);
    }

    // ------------------------------------------------------------------
    // Recommendation history + AI chat
    // ------------------------------------------------------------------

    private void seedRecommendationHistory(User user) {
        if (!recommendationHistoryRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).isEmpty()) {
            return;
        }
        RecommendationHistory nutrition = new RecommendationHistory();
        nutrition.setUser(user);
        nutrition.setServiceType("NUTRITION");
        nutrition.setRequestPayload("{\"goal\":\"MUSCLE_GAIN\",\"calories\":2900,\"protein_g\":180}");
        nutrition.setResponsePayload("{\"plan\":\"Lean Bulking 3 Day Rotation\",\"meals\":21}");
        nutrition.setSummary("Generated a 3-day lean bulking meal rotation");
        recommendationHistoryRepository.save(nutrition);

        RecommendationHistory exercise = new RecommendationHistory();
        exercise.setUser(user);
        exercise.setServiceType("EXERCISE");
        exercise.setRequestPayload("{\"target\":\"chest\",\"level\":\"INTERMEDIATE\",\"duration\":65}");
        exercise.setResponsePayload("{\"exercises\":[\"Barbell Bench Press\",\"Incline Dumbbell Press\",\"Cable Chest Flyes\"]}");
        exercise.setSummary("Recommended a 65 minute chest hypertrophy session");
        recommendationHistoryRepository.save(exercise);
    }

    private void seedChatMessages(User user) {
        if (!chatMessageRepository.findByUserIdOrderByCreatedAtAsc(user.getId()).isEmpty()) {
            return;
        }
        ChatMessage userMessage = new ChatMessage();
        userMessage.setUser(user);
        userMessage.setSender("USER");
        userMessage.setMessage("Build me a 3 day push pull legs program focused on muscle gain.");
        userMessage.setParsedIntent("PROGRAM_GENERATION");
        userMessage.setParsedJson("{\"goal\":\"MUSCLE_GAIN\",\"daysPerWeek\":3,\"split\":\"PPL\"}");
        chatMessageRepository.save(userMessage);

        ChatMessage coachMessage = new ChatMessage();
        coachMessage.setUser(user);
        coachMessage.setSender("COACH");
        coachMessage.setMessage("I created a 4-week PPL mesocycle with double progression. Start at RIR 2 and add reps before increasing load.");
        coachMessage.setParsedIntent("PROGRAM_GENERATION");
        coachMessage.setParsedJson("{\"goal\":\"MUSCLE_GAIN\",\"daysPerWeek\":3,\"split\":\"PPL\"}");
        coachMessage.setRecommendationsJson("[\"Barbell Bench Press\",\"Lat Pulldown\",\"Barbell Back Squat\"]");
        chatMessageRepository.save(coachMessage);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private BigDecimal d(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal grams(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal scaled(Double value, double factor) {
        if (value == null) {
            return null;
        }
        return BigDecimal.valueOf(value)
                .multiply(BigDecimal.valueOf(factor))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private Double scaledDouble(Double value, double factor) {
        BigDecimal result = scaled(value, factor);
        return result == null ? null : result.doubleValue();
    }

    private String num(Double value) {
        return value == null ? "null" : BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private record Portion(FoodItem food, double grams) {
    }

    private record ProgramExerciseSpec(String name, String primary, String secondary, String equipment,
                                       boolean compound, int sets, int repsMin, int repsMax, int rest) {
    }
}
