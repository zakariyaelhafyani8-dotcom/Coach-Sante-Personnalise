package com.gymtracker.config;

import com.gymtracker.model.*;
import com.gymtracker.profile.HealthProfile;
import com.gymtracker.profile.HealthProfileRepository;
import com.gymtracker.repository.ExerciseRepository;
import com.gymtracker.repository.RoleRepository;
import com.gymtracker.repository.UserRepository;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@Order(1)
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final HealthProfileRepository healthProfileRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.demo-enabled:true}")
    private boolean demoEnabled;

    public DataInitializer(UserRepository userRepository,
                           RoleRepository roleRepository,
                           HealthProfileRepository healthProfileRepository,
                           ExerciseRepository exerciseRepository,
                           WorkoutSessionRepository workoutSessionRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.healthProfileRepository = healthProfileRepository;
        this.exerciseRepository = exerciseRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_USER")));
        roleRepository.findByName("ROLE_ADMIN")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_ADMIN")));

        if (!demoEnabled) {
            return;
        }

        if (exerciseRepository.findFirstByNameIgnoreCase("Barbell Bench Press").isEmpty()) {
            seedExercises();
        }

        if (!userRepository.existsByEmail("alex@fitness.com")) {
            seedDemoUserWithWorkouts(userRole);
        }
    }

    private void seedExercises() {
        List<Exercise> exercises = new ArrayList<>();

        // CHEST
        exercises.add(new Exercise("Barbell Bench Press", MuscleGroup.CHEST, MuscleGroup.TRICEPS, Equipment.BARBELL,
                "Compound pushing movement targeting the pectoralis major.",
                "Lie flat on bench, grip barbell slightly wider than shoulder width, lower bar smoothly to mid-chest, press upwards explosively."));
        exercises.add(new Exercise("Incline Dumbbell Press", MuscleGroup.CHEST, MuscleGroup.SHOULDERS, Equipment.DUMBBELL,
                "Focuses on the upper clavicular head of the chest.",
                "Set bench to 30-45 degrees, press dumbbells overhead keeping wrists aligned over elbows."));
        exercises.add(new Exercise("Cable Chest Flyes", MuscleGroup.CHEST, null, Equipment.CABLE,
                "Isolation movement maximizing chest stretch and peak contraction.",
                "Bring pulleys forward in an hugging arc motion with a slight elbow bend, squeeze hard at peak contraction."));
        exercises.add(new Exercise("Chest Dips", MuscleGroup.CHEST, MuscleGroup.TRICEPS, Equipment.BODYWEIGHT,
                "Bodyweight movement leaning forward to target lower chest and triceps.",
                "Lean torso forward slightly, lower until elbows reach 90 degrees, push back up locking out chest."));
        exercises.add(new Exercise("Decline Barbell Press", MuscleGroup.CHEST, MuscleGroup.TRICEPS, Equipment.BARBELL,
                "Emphasizes the sternal lower fibers of the chest.",
                "Lie on decline bench, lower bar controlled to lower chest, press up."));

        // BACK
        exercises.add(new Exercise("Conventional Deadlift", MuscleGroup.BACK, MuscleGroup.LEGS, Equipment.BARBELL,
                "Full body posterior chain king exercise targeting lats, traps, and erectors.",
                "Stand mid-foot under barbell, hinge hips back, grip bar tightly, keep spine neutral, drive through the floor to lock out."));
        exercises.add(new Exercise("Lat Pulldown", MuscleGroup.BACK, MuscleGroup.BICEPS, Equipment.CABLE,
                "Wide grip vertical pull for latissimus dorsi width.",
                "Grip wide bar, pull down towards upper chest while retracting scapulae, slow controlled return."));
        exercises.add(new Exercise("Barbell Bent-Over Row", MuscleGroup.BACK, MuscleGroup.BICEPS, Equipment.BARBELL,
                "Horizontal pulling builder for back thickness and upper traps.",
                "Hinge hips to 45 degrees, pull barbell towards belly button, driving elbows back."));
        exercises.add(new Exercise("Pull-Ups", MuscleGroup.BACK, MuscleGroup.BICEPS, Equipment.BODYWEIGHT,
                "Classic bodyweight pull for back width and core stability.",
                "Grip pull-up bar palms facing away, pull chest up towards bar, control negative on the way down."));
        exercises.add(new Exercise("Seated Cable Row", MuscleGroup.BACK, MuscleGroup.BICEPS, Equipment.CABLE,
                "Targets mid-back, rhomboids, and lower lats.",
                "Sit upright, pull V-handle to lower abdomen, squeeze shoulder blades together for 1 second."));
        exercises.add(new Exercise("Face Pulls", MuscleGroup.BACK, MuscleGroup.SHOULDERS, Equipment.CABLE,
                "Rear delts, rhomboids, and rotator cuff postural exercise.",
                "Pull rope attachment towards eyes/face, rotating hands back and flaring elbows high."));

        // LEGS
        exercises.add(new Exercise("Barbell Back Squat", MuscleGroup.LEGS, MuscleGroup.CORE, Equipment.BARBELL,
                "Foundational lower body compound exercise for quadriceps, glutes, and core.",
                "Place bar across upper traps, brace core, squat down until hip crease is parallel with knees, drive up through heels."));
        exercises.add(new Exercise("Romanian Deadlift (RDL)", MuscleGroup.LEGS, MuscleGroup.BACK, Equipment.BARBELL,
                "Hip-hinge hamstring and glute isolation builder.",
                "Slight bend in knees, push hips back while sliding barbell down shins, feel deep hamstring stretch, squeeze glutes to return."));
        exercises.add(new Exercise("Leg Press", MuscleGroup.LEGS, null, Equipment.MACHINE,
                "Heavy quad and glute machine movement without spinal loading.",
                "Position feet shoulder width on sled, release safety, lower weight until 90 degrees knee bend, push sled smoothly."));
        exercises.add(new Exercise("Leg Extension", MuscleGroup.LEGS, null, Equipment.MACHINE,
                "Pure quad isolation movement.",
                "Sit with shin pads just above ankles, extend legs fully, hold peak contraction for 1 second."));
        exercises.add(new Exercise("Lying Leg Curl", MuscleGroup.LEGS, null, Equipment.MACHINE,
                "Hamstring isolation through knee flexion.",
                "Lie face down, curl roller pad towards glutes, control the eccentric descent."));
        exercises.add(new Exercise("Bulgarian Split Squat", MuscleGroup.LEGS, null, Equipment.DUMBBELL,
                "Unilateral leg movement fixing imbalances and building single-leg strength.",
                "Elevate rear foot on bench, hold dumbbells, lower front knee to 90 degrees, push through front foot."));

        // SHOULDERS
        exercises.add(new Exercise("Overhead Barbell Press", MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS, Equipment.BARBELL,
                "Vertical pressing compound movement for anterior/lateral deltoids and triceps.",
                "Stand tall, bar resting at clavicle, press overhead moving head slightly back then through at lockout."));
        exercises.add(new Exercise("Dumbbell Lateral Raise", MuscleGroup.SHOULDERS, null, Equipment.DUMBBELL,
                "Key exercise for lateral deltoid width and V-taper physique.",
                "Raise dumbbells out to sides with slight bend in elbows until shoulder height, pause, slow negative."));
        exercises.add(new Exercise("Arnold Press", MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS, Equipment.DUMBBELL,
                "Rotational dumbbell press engaging all deltoid heads.",
                "Start with dumbbells at chin palms facing in, rotate palms outwards as you press overhead."));
        exercises.add(new Exercise("Rear Delt Reverse Flyes", MuscleGroup.SHOULDERS, MuscleGroup.BACK, Equipment.DUMBBELL,
                "Isolates posterior deltoids and upper back.",
                "Hinge forward at waist, fly dumbbells outwards keeping slight elbow bend, squeeze rear delts."));

        // BICEPS
        exercises.add(new Exercise("Barbell Bicep Curl", MuscleGroup.BICEPS, null, Equipment.BARBELL,
                "Standard mass builder for bicep brachii.",
                "Hold barbell with underhand grip, curl upwards pinning elbows to ribcage, squeeze biceps at top."));
        exercises.add(new Exercise("Incline Dumbbell Curl", MuscleGroup.BICEPS, null, Equipment.DUMBBELL,
                "Stretches the long head of the bicep behind the torso.",
                "Sit on incline bench at 60 degrees, curl dumbbells upward with supination at peak."));
        exercises.add(new Exercise("Hammer Curl", MuscleGroup.BICEPS, null, Equipment.DUMBBELL,
                "Neutral grip curl targeting brachialis and brachioradialis for arm thickness.",
                "Palms facing inward, curl dumbbells upwards keeping wrists neutral and stationary."));
        exercises.add(new Exercise("Preacher Curl", MuscleGroup.BICEPS, null, Equipment.CABLE,
                "Strict isolation eliminating shoulder momentum.",
                "Rest arms on preacher pad, curl bar towards forehead, lower under strict control."));

        // TRICEPS
        exercises.add(new Exercise("Tricep Rope Pushdown", MuscleGroup.TRICEPS, null, Equipment.CABLE,
                "Isolates lateral head of the tricep with flared rope finish.",
                "Push rope attachment down until arms lock out, spread ropes apart at bottom for peak contraction."));
        exercises.add(new Exercise("Skull Crushers", MuscleGroup.TRICEPS, null, Equipment.BARBELL,
                "Lying triceps extension targeting long head.",
                "Lie flat, hold EZ-bar above chest, bend elbows lowering bar towards forehead, extend elbows to lockout."));
        exercises.add(new Exercise("Overhead Cable Tricep Extension", MuscleGroup.TRICEPS, null, Equipment.CABLE,
                "Deep stretch on the long head of the tricep in an overhead position.",
                "Face away from cable tower, pull rope overhead extending elbows forward."));
        exercises.add(new Exercise("Close-Grip Bench Press", MuscleGroup.TRICEPS, MuscleGroup.CHEST, Equipment.BARBELL,
                "Heavy compound pressing with shoulder-width grip emphasizing triceps.",
                "Grip barbell shoulder-width apart, keep elbows tucked to sides, press from chest to lockout."));

        // CORE
        exercises.add(new Exercise("Hanging Leg Raises", MuscleGroup.CORE, null, Equipment.BODYWEIGHT,
                "Advanced abdominal and hip flexor movement.",
                "Hang from bar, raise legs up to 90 degrees or touch bar with toes without swinging."));
        exercises.add(new Exercise("Cable Woodchoppers", MuscleGroup.CORE, null, Equipment.CABLE,
                "Rotational oblique and core power builder.",
                "Rotate torso across body diagonally using cable resistance, keeping core braced throughout."));
        exercises.add(new Exercise("Plank", MuscleGroup.CORE, null, Equipment.BODYWEIGHT,
                "Isometric anti-extension core stability exercise.",
                "Hold forearm plank position with glutes squeezed, hips level, and core braced."));

        // CALVES
        exercises.add(new Exercise("Standing Calf Raises", MuscleGroup.CALVES, null, Equipment.MACHINE,
                "Heavy gastrocnemius calf builder.",
                "Place balls of feet on platform, lower heels for deep stretch, push up onto toes and hold peak."));

        exercises.removeIf(ex -> exerciseRepository.findFirstByNameIgnoreCase(ex.getName()).isPresent());
        exerciseRepository.saveAll(exercises);
    }

    private void seedDemoUserWithWorkouts(Role userRole) {
        User alex = new User();
        alex.setEmail("alex@fitness.com");
        alex.setPassword(passwordEncoder.encode("password123"));
        alex.setFullName("Alex Rivera");
        alex.setAge(26);
        alex.setGender("MALE");
        alex.setHeightCm(180.0);
        alex.setWeightKg(82.5);
        alex.setTargetWeightKg(85.0);
        alex.setFitnessGoal("MUSCLE_GAIN");
        alex.setExperienceLevel("INTERMEDIATE");
        alex.setEnabled(true);
        alex.addRole(userRole);

        User savedUser = userRepository.save(alex);

        HealthProfile hp = new HealthProfile();
        hp.setUser(savedUser);
        hp.setAge(26);
        hp.setGender("MALE");
        hp.setHeightCm(180.0);
        hp.setWeightKg(82.5);
        hp.setTargetWeightKg(85.0);
        hp.setFitnessGoal("MUSCLE_GAIN");
        hp.setExperienceLevel("INTERMEDIATE");
        hp.setActivityLevel("ACTIVE");
        hp.setPhysicalActivityScore(80);
        hp.setSleepGoalHours(8.0);
        hp.setRestingHeartRate(64);
        healthProfileRepository.save(hp);

        // Find exercises
        Exercise bench = exerciseRepository.searchExercises(savedUser.getId(), "Barbell Bench Press").get(0);
        Exercise inclineDb = exerciseRepository.searchExercises(savedUser.getId(), "Incline Dumbbell Press").get(0);
        Exercise cableFly = exerciseRepository.searchExercises(savedUser.getId(), "Cable Chest Flyes").get(0);
        Exercise tricepPush = exerciseRepository.searchExercises(savedUser.getId(), "Tricep Rope Pushdown").get(0);

        Exercise squat = exerciseRepository.searchExercises(savedUser.getId(), "Barbell Back Squat").get(0);
        Exercise rdl = exerciseRepository.searchExercises(savedUser.getId(), "Romanian Deadlift").get(0);
        Exercise legExt = exerciseRepository.searchExercises(savedUser.getId(), "Leg Extension").get(0);

        Exercise deadlift = exerciseRepository.searchExercises(savedUser.getId(), "Conventional Deadlift").get(0);
        Exercise latPull = exerciseRepository.searchExercises(savedUser.getId(), "Lat Pulldown").get(0);
        Exercise barbellCurl = exerciseRepository.searchExercises(savedUser.getId(), "Barbell Bicep Curl").get(0);

        Exercise ohp = exerciseRepository.searchExercises(savedUser.getId(), "Overhead Barbell Press").get(0);
        Exercise latRaise = exerciseRepository.searchExercises(savedUser.getId(), "Dumbbell Lateral Raise").get(0);

        LocalDate today = LocalDate.now();

        // 4 WEEKS AGO: CHEST & TRICEPS (Day -28)
        createSession(savedUser, today.minusDays(28), "Chest & Triceps Power", 65, List.of(
                createWorkoutEx(bench, 0, List.of(new double[]{75, 10}, new double[]{80, 8}, new double[]{80, 8})),
                createWorkoutEx(inclineDb, 1, List.of(new double[]{24, 10}, new double[]{26, 8}, new double[]{26, 8})),
                createWorkoutEx(tricepPush, 2, List.of(new double[]{25, 12}, new double[]{30, 10}, new double[]{30, 10}))
        ));

        // 4 WEEKS AGO: BACK & BICEPS (Day -26)
        createSession(savedUser, today.minusDays(26), "Back & Biceps Thickness", 60, List.of(
                createWorkoutEx(deadlift, 0, List.of(new double[]{120, 6}, new double[]{130, 5}, new double[]{135, 5})),
                createWorkoutEx(latPull, 1, List.of(new double[]{55, 10}, new double[]{60, 8}, new double[]{60, 8})),
                createWorkoutEx(barbellCurl, 2, List.of(new double[]{30, 10}, new double[]{32.5, 8}, new double[]{32.5, 8}))
        ));

        // 4 WEEKS AGO: LEGS & SHOULDERS (Day -24)
        createSession(savedUser, today.minusDays(24), "Leg Day & Delts", 70, List.of(
                createWorkoutEx(squat, 0, List.of(new double[]{95, 8}, new double[]{100, 6}, new double[]{100, 6})),
                createWorkoutEx(rdl, 1, List.of(new double[]{80, 10}, new double[]{85, 8}, new double[]{85, 8})),
                createWorkoutEx(ohp, 2, List.of(new double[]{45, 8}, new double[]{47.5, 6}, new double[]{47.5, 6})),
                createWorkoutEx(latRaise, 3, List.of(new double[]{10, 12}, new double[]{12, 10}, new double[]{12, 10}))
        ));

        // 3 WEEKS AGO: CHEST (Day -21)
        createSession(savedUser, today.minusDays(21), "Chest Hypertrophy", 60, List.of(
                createWorkoutEx(bench, 0, List.of(new double[]{80, 8}, new double[]{82.5, 7}, new double[]{82.5, 7})),
                createWorkoutEx(inclineDb, 1, List.of(new double[]{26, 9}, new double[]{28, 7}, new double[]{28, 7})),
                createWorkoutEx(cableFly, 2, List.of(new double[]{14, 12}, new double[]{16, 10}, new double[]{16, 10}))
        ));

        // 3 WEEKS AGO: BACK (Day -19)
        createSession(savedUser, today.minusDays(19), "Back Strength", 60, List.of(
                createWorkoutEx(deadlift, 0, List.of(new double[]{130, 5}, new double[]{140, 5}, new double[]{145, 4})),
                createWorkoutEx(latPull, 1, List.of(new double[]{60, 10}, new double[]{65, 8}, new double[]{65, 7}))
        ));

        // 2 WEEKS AGO: CHEST & TRICEPS (Day -14)
        createSession(savedUser, today.minusDays(14), "Chest & Arms Focus", 65, List.of(
                createWorkoutEx(bench, 0, List.of(new double[]{82.5, 8}, new double[]{85, 6}, new double[]{85, 6})),
                createWorkoutEx(inclineDb, 1, List.of(new double[]{28, 8}, new double[]{30, 6}, new double[]{30, 6})),
                createWorkoutEx(tricepPush, 2, List.of(new double[]{30, 12}, new double[]{35, 10}, new double[]{35, 9}))
        ));

        // 2 WEEKS AGO: LEGS (Day -12)
        createSession(savedUser, today.minusDays(12), "Leg Annihilation", 70, List.of(
                createWorkoutEx(squat, 0, List.of(new double[]{100, 8}, new double[]{105, 6}, new double[]{110, 5})),
                createWorkoutEx(rdl, 1, List.of(new double[]{85, 8}, new double[]{90, 8}, new double[]{90, 7})),
                createWorkoutEx(legExt, 2, List.of(new double[]{60, 12}, new double[]{65, 10}, new double[]{70, 10}))
        ));

        // 1 WEEK AGO: CHEST & DELTS (Day -7)
        createSession(savedUser, today.minusDays(7), "Push Day Heavy", 65, List.of(
                createWorkoutEx(bench, 0, List.of(new double[]{85, 8}, new double[]{87.5, 6}, new double[]{87.5, 5})),
                createWorkoutEx(ohp, 1, List.of(new double[]{47.5, 8}, new double[]{50, 6}, new double[]{52.5, 5})),
                createWorkoutEx(latRaise, 2, List.of(new double[]{12, 12}, new double[]{14, 10}, new double[]{14, 10}))
        ));

        // 5 DAYS AGO: BACK & BICEPS (Day -5)
        createSession(savedUser, today.minusDays(5), "Pull Day Destroyer", 65, List.of(
                createWorkoutEx(deadlift, 0, List.of(new double[]{140, 5}, new double[]{150, 4}, new double[]{155, 3})),
                createWorkoutEx(latPull, 1, List.of(new double[]{65, 10}, new double[]{70, 8}, new double[]{70, 8})),
                createWorkoutEx(barbellCurl, 2, List.of(new double[]{32.5, 10}, new double[]{35, 8}, new double[]{35, 7}))
        ));

        // 3 DAYS AGO: LEGS (Day -3)
        createSession(savedUser, today.minusDays(3), "Quad & Glute Power", 65, List.of(
                createWorkoutEx(squat, 0, List.of(new double[]{105, 8}, new double[]{110, 6}, new double[]{115, 5})),
                createWorkoutEx(rdl, 1, List.of(new double[]{90, 8}, new double[]{95, 7}, new double[]{95, 6}))
        ));

        // 1 DAY AGO: CHEST & TRICEPS PEAK (Day -1)
        createSession(savedUser, today.minusDays(1), "Chest & Triceps PR Day", 65, List.of(
                createWorkoutEx(bench, 0, List.of(new double[]{87.5, 8}, new double[]{90, 6}, new double[]{92.5, 4})),
                createWorkoutEx(inclineDb, 1, List.of(new double[]{30, 8}, new double[]{32, 6}, new double[]{32, 6})),
                createWorkoutEx(cableFly, 2, List.of(new double[]{16, 12}, new double[]{18, 10}, new double[]{18, 9})),
                createWorkoutEx(tricepPush, 3, List.of(new double[]{35, 12}, new double[]{40, 10}, new double[]{40, 8}))
        ));
    }

    private WorkoutExercise createWorkoutEx(Exercise ex, int order, List<double[]> setsData) {
        WorkoutExercise we = new WorkoutExercise();
        we.setExercise(ex);
        we.setOrderIndex(order);
        int setNum = 1;
        for (double[] pair : setsData) {
            we.addExerciseSet(new ExerciseSet(setNum++, pair[0], (int) pair[1]));
        }
        return we;
    }

    private void createSession(User user, LocalDate date, String title, int duration, List<WorkoutExercise> exercises) {
        WorkoutSession session = new WorkoutSession();
        session.setUser(user);
        session.setSessionDate(date);
        session.setTitle(title);
        session.setDurationMinutes(duration);
        for (WorkoutExercise we : exercises) {
            session.addWorkoutExercise(we);
        }
        workoutSessionRepository.save(session);
    }
}
