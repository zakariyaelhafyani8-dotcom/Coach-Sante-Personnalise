package com.gymtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.ai.AiDtos;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.ai.AiServiceException;
import com.gymtracker.dto.AuthRequest;
import com.gymtracker.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CoachSanteIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiServiceClient aiServiceClient;

    private String registerAndGetToken(String email, String fullName) throws Exception {
        RegisterRequest reg = new RegisterRequest();
        reg.setEmail(email);
        reg.setPassword("secret123");
        reg.setFullName(fullName);
        reg.setAge(28);
        reg.setGender("MALE");
        reg.setHeightCm(178.0);
        reg.setWeightKg(80.0);
        reg.setTargetWeightKg(76.0);
        reg.setFitnessGoal("FAT_LOSS");
        reg.setExperienceLevel("BEGINNER");

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.roles", hasItem("ROLE_USER")))
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void unauthenticatedRequestsReturn401AndOpenApiIsAccessible() throws Exception {
        mockMvc.perform(get("/api/profiles/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/ai/coach']").exists())
                .andExpect(jsonPath("$.paths['/api/workouts']").exists());
    }

    @Test
    void adminEndpointRequiresAdminRole() throws Exception {
        String userToken = registerAndGetToken("rolecheck@test.com", "Role Check");

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@test.com", roles = {"ADMIN"})
    void adminCanListUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk());
    }

    @Test
    void authProfileGoalsWorkoutsProgressAndUserIsolation() throws Exception {
        String tokenA = registerAndGetToken("alice@test.com", "Alice Test");
        String tokenB = registerAndGetToken("bob@test.com", "Bob Test");

        // Login works
        AuthRequest login = new AuthRequest();
        login.setEmail("alice@test.com");
        login.setPassword("secret123");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@test.com"));

        // Profile GET & PUT
        mockMvc.perform(get("/api/profiles/me")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bmi").isNumber());

        mockMvc.perform(put("/api/profiles/me")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dietaryPreference\":\"vegetarian\",\"activityLevel\":\"MODERATE\",\"physicalActivityScore\":65}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dietaryPreference").value("vegetarian"))
                .andExpect(jsonPath("$.physicalActivityScore").value(65));

        // Goals
        MvcResult goalRes = mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalType\":\"FAT_LOSS\",\"dailyCalorieTarget\":2100,\"weeklyWorkoutTarget\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalType").value("FAT_LOSS"))
                .andReturn();
        long goalId = objectMapper.readTree(goalRes.getResponse().getContentAsString()).get("id").asLong();

        // Bob cannot delete Alice's goal
        mockMvc.perform(delete("/api/goals/" + goalId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        // Exercise + Workout + Analytics
        MvcResult exRes = mockMvc.perform(post("/api/exercises")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Dumbbell Press\",\"muscleGroup\":\"CHEST\",\"equipment\":\"DUMBBELL\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long exId = objectMapper.readTree(exRes.getResponse().getContentAsString()).get("id").asLong();

        String workoutJson = """
                {
                  "sessionDate": "2026-11-25",
                  "title": "Chest Session",
                  "durationMinutes": 45,
                  "exercises": [{
                    "exerciseId": %d,
                    "orderIndex": 0,
                    "sets": [{"setNumber": 1, "weightKg": 25.0, "reps": 10, "isWarmup": false}]
                  }]
                }
                """.formatted(exId);

        MvcResult wsRes = mockMvc.perform(post("/api/workouts")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(workoutJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVolumeKg").value(250.0))
                .andReturn();
        long wsId = objectMapper.readTree(wsRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/workouts/" + wsId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/analytics?period=MONTH")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWorkouts").value(1));

        // Progress record updates weight
        mockMvc.perform(post("/api/progress")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"weightKg\":78.5,\"waistCm\":82.0,\"notes\":\"Week 2 check-in\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(78.5));

        mockMvc.perform(get("/api/progress")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void aiCoachWorkoutGenerationNutritionLifestyleAndHistoryFlow() throws Exception {
        String token = registerAndGetToken("aiuser@test.com", "AI Athlete");

        AiDtos.ParsedRequestDto parsed = new AiDtos.ParsedRequestDto();
        parsed.setIntent("workout_generation");
        parsed.setPrimaryMuscles(List.of("chest"));
        parsed.setEquipment(List.of("dumbbell"));
        parsed.setExcludedEquipment(List.of("barbell"));
        parsed.setDurationMinutes(45);
        parsed.setRecommenderRequest("chest dumbbell beginner");

        AiDtos.ExerciseRecItemDto recItem = new AiDtos.ExerciseRecItemDto();
        recItem.setExerciseId("kinetic:test-db-press");
        recItem.setName("Dumbbell Bench Press");
        recItem.setScore(0.91);
        recItem.setMatched("primary_muscles=chest, equipment=dumbbell");
        recItem.setDescription("Chest dumbbell press");

        AiDtos.ExerciseRecResponseDto recResp = new AiDtos.ExerciseRecResponseDto();
        recResp.setRequest("chest dumbbell beginner");
        recResp.setTopN(5);
        recResp.setCount(1);
        recResp.setRecommendations(List.of(recItem));

        when(aiServiceClient.parseNlp(anyString())).thenReturn(parsed);
        when(aiServiceClient.recommendExercises(anyString(), anyMap(), anyList(), anyList(), anyInt(), anyDouble()))
                .thenReturn(recResp);

        // 1. Coach endpoint
        mockMvc.perform(post("/api/ai/coach")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"45 min beginner chest dumbbell without barbell\",\"topN\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parsed.intent").value("workout_generation"))
                .andExpect(jsonPath("$.recommendations[0].name").value("Dumbbell Bench Press"));

        mockMvc.perform(get("/api/ai/chat")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // 2. Generate workout plan via AI
        mockMvc.perform(post("/api/workouts/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"My AI Chest Plan\",\"prompt\":\"45 min beginner chest dumbbell\",\"exerciseCount\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("AI_GENERATED"))
                .andExpect(jsonPath("$.exercises[0].exerciseName").value("Dumbbell Bench Press"));

        // 3. Nutrition AI recommendation
        AiDtos.NutritionRecResponseDto nutResp = new AiDtos.NutritionRecResponseDto();
        nutResp.setGoal("weight_loss");
        nutResp.setInferred(true);
        nutResp.setCount(1);
        nutResp.setItems(List.of(Map.of("name", "Lentils", "category", "legume", "score", 0.88)));

        when(aiServiceClient.recommendNutrition(anyMap(), any(), any(), anyInt(), anyList()))
                .thenReturn(nutResp);

        mockMvc.perform(post("/api/ai/nutrition/recommend")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"diet\":\"vegetarian\",\"topN\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goal").value("weight_loss"))
                .andExpect(jsonPath("$.items[0].name").value("Lentils"));

        // 4. Lifestyle AI analysis -> triggers notification when risks present
        AiDtos.LifestyleAnalyzeResponseDto lifeResp = new AiDtos.LifestyleAnalyzeResponseDto();
        lifeResp.setCluster(10);
        lifeResp.setLabel("short sleep · high stress");
        lifeResp.setFit(0.72);
        lifeResp.setDistance(0.39);
        lifeResp.setTraits(List.of("short sleep", "high stress"));
        lifeResp.setStrengths(List.of());
        lifeResp.setRisks(List.of("sleep duration below 7 hours"));
        lifeResp.setAdvice(List.of("Aim for 7 to 9 hours of sleep"));
        lifeResp.setNeighbors(List.of(Map.of("profile_id", 2, "distance", 0.15)));

        when(aiServiceClient.analyzeLifestyle(anyMap())).thenReturn(lifeResp);

        mockMvc.perform(post("/api/ai/lifestyle/analyze")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sleepDuration\":5.5,\"qualityOfSleep\":4,\"stressLevel\":8,\"dailySteps\":4200}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cluster").value(10));

        // Notification generated & readable
        MvcResult notifRes = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].isRead").value(false))
                .andReturn();
        long notifId = objectMapper.readTree(notifRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        mockMvc.perform(patch("/api/notifications/" + notifId + "/read")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isRead").value(true));

        // Unified History contains entries
        mockMvc.perform(get("/api/history")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations", hasSize(4)))
                .andExpect(jsonPath("$.timeline", hasSize(greaterThanOrEqualTo(5))));
    }

    @Test
    void aiServiceUnavailableReturns503() throws Exception {
        String token = registerAndGetToken("erruser@test.com", "Err User");
        when(aiServiceClient.parseNlp(anyString()))
                .thenThrow(new AiServiceException("nlp-service", HttpStatus.SERVICE_UNAVAILABLE, "nlp-service is unavailable"));

        mockMvc.perform(post("/api/ai/coach")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"chest workout\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.details.service").value("nlp-service"));
    }
}
