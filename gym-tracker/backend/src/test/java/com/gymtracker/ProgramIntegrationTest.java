package com.gymtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.ai.AiDtos;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProgramIntegrationTest {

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
        reg.setAge(29);
        reg.setGender("MALE");
        reg.setHeightCm(180.0);
        reg.setWeightKg(82.0);
        reg.setTargetWeightKg(78.0);
        reg.setFitnessGoal("MUSCLE_GAIN");
        reg.setExperienceLevel("INTERMEDIATE");

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private AiDtos.ProgramTemplateDto template() {
        AiDtos.ProgramExerciseDto press = new AiDtos.ProgramExerciseDto();
        press.setExerciseId("kinetic:test-program-press");
        press.setName("Program Bench Press");
        press.setDescription("Compound chest press");
        press.setImageUrl("https://example.com/press.png");
        press.setOrderIndex(0);
        press.setPrimaryMuscles(List.of("chest"));
        press.setSecondaryMuscles(List.of("triceps"));
        press.setEquipment("barbell");
        press.setLevel("intermediate");
        press.setIsCompound(true);
        press.setSets(4);
        press.setRepsMin(6);
        press.setRepsMax(10);
        press.setRir(2);
        press.setRestSeconds(150);
        press.setTempo("2-0-2");
        press.setProgressionNote("Double progression");
        press.setMatched("primary_muscles=chest");

        AiDtos.ProgramExerciseDto row = new AiDtos.ProgramExerciseDto();
        row.setExerciseId("kinetic:test-program-row");
        row.setName("Program Cable Row");
        row.setOrderIndex(1);
        row.setPrimaryMuscles(List.of("latissimus_dorsi"));
        row.setEquipment("cable");
        row.setIsCompound(true);
        row.setSets(3);
        row.setRepsMin(8);
        row.setRepsMax(12);
        row.setRir(2);
        row.setRestSeconds(90);
        row.setTempo("2-1-2");
        row.setProgressionNote("Double progression");

        AiDtos.ProgramDayDto upper = new AiDtos.ProgramDayDto();
        upper.setDayIndex(1);
        upper.setName("Day 1 - Upper");
        upper.setFocusMuscles(List.of("Chest", "Back"));
        upper.setEstimatedDurationMinutes(55);
        upper.setExercises(List.of(press, row));

        AiDtos.ProgramDayDto lower = new AiDtos.ProgramDayDto();
        lower.setDayIndex(2);
        lower.setName("Day 2 - Lower");
        lower.setFocusMuscles(List.of("Quads", "Hamstrings"));
        lower.setEstimatedDurationMinutes(50);
        lower.setExercises(List.of(press));

        AiDtos.ProgressionRuleDto progression = new AiDtos.ProgressionRuleDto();
        progression.setType("double_progression");
        progression.setWeeks(4);
        progression.setDeloadWeek(4);
        progression.setWeeklyLoadIncrementPct(2.5);
        progression.setWeeklySetIncrement(1);
        progression.setReassessment("Final week deload and reassessment");

        AiDtos.ProgramTemplateDto template = new AiDtos.ProgramTemplateDto();
        template.setGeneratorVersion("1.0.0");
        template.setTitle("Intermediate Upper Lower");
        template.setGoal("muscle_gain");
        template.setExperienceLevel("intermediate");
        template.setSplit("upper_lower");
        template.setDaysPerWeek(2);
        template.setWeeks(4);
        template.setSeed(42L);
        template.setSessions(List.of(upper, lower));
        template.setWeeklyVolumeSets(Map.of("chest", 7, "back", 3));
        template.setProgression(progression);
        template.setAssumptions(List.of("Only available equipment was used"));
        return template;
    }

    @Test
    void generateListVersionFeedbackAndDeleteProgram() throws Exception {
        String token = registerAndGetToken("programflow@test.com", "Program Flow");
        when(aiServiceClient.generateProgram(anyMap())).thenReturn(template());

        String body = """
                {
                  "request": "intermediate upper lower 4 days",
                  "goal": "muscle_gain",
                  "experienceLevel": "intermediate",
                  "daysPerWeek": 4,
                  "sessionDurationMinutes": 60,
                  "weeks": 4
                }
                """;

        MvcResult created = mockMvc.perform(post("/api/programs/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Intermediate Upper Lower"))
                .andExpect(jsonPath("$.split").value("upper_lower"))
                .andExpect(jsonPath("$.currentVersionNumber").value(1))
                .andExpect(jsonPath("$.version.versionNumber").value(1))
                .andExpect(jsonPath("$.version.days", hasSize(2)))
                .andExpect(jsonPath("$.version.days[0].exercises[0].exerciseName").value("Program Bench Press"))
                .andExpect(jsonPath("$.version.days[0].exercises[0].sets").value(4))
                .andExpect(jsonPath("$.version.days[0].exercises[0].repsMin").value(6))
                .andExpect(jsonPath("$.version.weeklyVolumeSets.chest").value(7))
                .andReturn();

        long programId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/programs")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(programId))
                .andExpect(jsonPath("$[0].totalExercises").value(3));

        mockMvc.perform(get("/api/programs/" + programId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versions", hasSize(1)));

        mockMvc.perform(get("/api/programs/" + programId + "/versions/1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days[1].name").value("Day 2 - Lower"));

        mockMvc.perform(patch("/api/programs/" + programId + "/status")
                        .param("status", "PAUSED")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));

        mockMvc.perform(post("/api/programs/" + programId + "/feedback")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":7,\"painLevel\":1,\"completionPct\":90,\"weekIndex\":1,\"dayIndex\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.difficulty").value(7));

        mockMvc.perform(get("/api/programs/" + programId + "/feedback")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/programs/" + programId + "/adaptations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(delete("/api/programs/" + programId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/programs/" + programId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void sessionLinkageEvaluationAndReassessmentCreateNewVersion() throws Exception {
        String token = registerAndGetToken("programeval@test.com", "Program Eval");
        when(aiServiceClient.generateProgram(anyMap())).thenReturn(template());

        MvcResult created = mockMvc.perform(post("/api/programs/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"request\":\"upper lower hypertrophy\"}"))
                .andExpect(status().isOk())
                .andReturn();
        var createdJson = objectMapper.readTree(created.getResponse().getContentAsString());
        long programId = createdJson.get("id").asLong();
        long versionId = createdJson.get("version").get("id").asLong();
        long dayId = createdJson.get("version").get("days").get(0).get("id").asLong();
        long exerciseId = createdJson.get("version").get("days").get(0).get("exercises").get(0).get("exerciseId").asLong();

        String workoutBody = """
                {
                  "sessionDate": "2026-11-30",
                  "title": "Program Day 1",
                  "durationMinutes": 50,
                  "programVersionId": %d,
                  "programDayId": %d,
                  "weekIndex": 1,
                  "exercises": [{
                    "exerciseId": %d,
                    "orderIndex": 0,
                    "sets": [{"setNumber": 1, "weightKg": 60.0, "reps": 8}]
                  }]
                }
                """.formatted(versionId, dayId, exerciseId);

        MvcResult workout = mockMvc.perform(post("/api/workouts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(workoutBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.programVersionId").value(versionId))
                .andExpect(jsonPath("$.programDayId").value(dayId))
                .andExpect(jsonPath("$.weekIndex").value(1))
                .andReturn();
        long sessionId = objectMapper.readTree(workout.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/programs/" + programId + "/feedback")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"difficulty\":9,\"painLevel\":8,\"completionPct\":50,"
                                + "\"weekIndex\":1,\"dayIndex\":1,\"workoutSessionId\":" + sessionId + "}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/programs/" + programId + "/evaluation")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedSessions").value(1))
                .andExpect(jsonPath("$.recommendation").value("DELOAD"))
                .andExpect(jsonPath("$.averagePain").value(8.0));

        mockMvc.perform(post("/api/programs/" + programId + "/reassess")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentVersionNumber").value(2))
                .andExpect(jsonPath("$.version.versionNumber").value(2))
                .andExpect(jsonPath("$.version.days[0].exercises[0].sets").value(2));

        mockMvc.perform(get("/api/programs/" + programId + "/adaptations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fromVersion").value(1))
                .andExpect(jsonPath("$[0].toVersion").value(2))
                .andExpect(jsonPath("$[0].reason", containsString("DELOAD")));
    }

    @Test
    void idempotencyKeyReturnsSameProgramWithoutCallingAiTwice() throws Exception {
        String token = registerAndGetToken("programidem@test.com", "Program Idem");
        when(aiServiceClient.generateProgram(anyMap())).thenReturn(template());

        String body = "{\"request\":\"upper lower\",\"daysPerWeek\":2}";

        MvcResult first = mockMvc.perform(post("/api/programs/generate")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "test-key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        MvcResult second = mockMvc.perform(post("/api/programs/generate")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "test-key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        long firstId = objectMapper.readTree(first.getResponse().getContentAsString()).get("id").asLong();
        long secondId = objectMapper.readTree(second.getResponse().getContentAsString()).get("id").asLong();
        org.junit.jupiter.api.Assertions.assertEquals(firstId, secondId);
        verify(aiServiceClient, times(1)).generateProgram(anyMap());
    }

    @Test
    void programIsolationAndValidation() throws Exception {
        String owner = registerAndGetToken("programowner@test.com", "Program Owner");
        String stranger = registerAndGetToken("programstranger@test.com", "Program Stranger");
        when(aiServiceClient.generateProgram(anyMap())).thenReturn(template());

        MvcResult created = mockMvc.perform(post("/api/programs/generate")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"request\":\"upper lower\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long programId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/programs/" + programId)
                        .header("Authorization", "Bearer " + stranger))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/programs/generate")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"request\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/programs")
                        .header("Authorization", "Bearer " + stranger))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void echoesOrGeneratesRequestIdHeader() throws Exception {
        String token = registerAndGetToken("programcorr@test.com", "Program Correlation");

        mockMvc.perform(get("/api/programs")
                        .header("Authorization", "Bearer " + token)
                        .header("X-Request-Id", "corr-test-42"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "corr-test-42"));

        mockMvc.perform(get("/api/programs")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"));
    }

    @Test
    void previewAndSaveEditCreatesUserEditVersionPreservesMetadataAndDetectsConflicts() throws Exception {
        String owner = registerAndGetToken("programedit@test.com", "Program Editor");
        String stranger = registerAndGetToken("programeditstranger@test.com", "Program Edit Stranger");
        when(aiServiceClient.generateProgram(anyMap())).thenReturn(template());

        // Create a catalog exercise to add / replace with
        MvcResult customExResult = mockMvc.perform(post("/api/exercises")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Incline Dumbbell Fly",
                                  "muscleGroup": "CHEST",
                                  "secondaryMuscle": "SHOULDERS",
                                  "equipment": "DUMBBELL",
                                  "description": "Catalog incline fly",
                                  "instructions": "Lower dumbbells in an arc",
                                  "imageUrl": "https://example.com/fly.png",
                                  "level": "beginner",
                                  "category": "isolation"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long catalogFlyId = objectMapper.readTree(customExResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult created = mockMvc.perform(post("/api/programs/generate")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "request": "intermediate upper lower",
                                  "equipmentAvailable": ["barbell", "cable", "dumbbell"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version.origin").value("AI_GENERATED"))
                .andReturn();

        var createdJson = objectMapper.readTree(created.getResponse().getContentAsString());
        long programId = createdJson.get("id").asLong();
        var day1 = createdJson.get("version").get("days").get(0);
        var day2 = createdJson.get("version").get("days").get(1);
        long day1Id = day1.get("id").asLong();
        long day2Id = day2.get("id").asLong();
        long pressProgramExId = day1.get("exercises").get(0).get("id").asLong();
        long pressCatalogExId = day1.get("exercises").get(0).get("exerciseId").asLong();
        long rowProgramExId = day1.get("exercises").get(1).get("id").asLong();
        long rowCatalogExId = day1.get("exercises").get(1).get("exerciseId").asLong();

        // Preview adding a 3rd day, reordering/renaming days, replacing row with catalog fly, keeping press unchanged
        String previewPayload = """
                {
                  "baseVersionNumber": 1,
                  "notes": "Added Core/Pump day and swapped cable row",
                  "days": [
                    {
                      "programDayId": %d,
                      "dayIndex": 1,
                      "name": "Day 1 - Lower Moved First",
                      "focusMuscles": ["Quads", "Hamstrings"],
                      "exercises": [
                        {
                          "programExerciseId": %d,
                          "exerciseId": %d,
                          "sets": 4,
                          "repsMin": 6,
                          "repsMax": 10,
                          "rir": 2,
                          "restSeconds": 150
                        }
                      ]
                    },
                    {
                      "programDayId": %d,
                      "dayIndex": 2,
                      "name": "Day 2 - Upper Heavy",
                      "focusMuscles": ["Chest"],
                      "exercises": [
                        {
                          "programExerciseId": %d,
                          "exerciseId": %d,
                          "sets": 5,
                          "repsMin": 6,
                          "repsMax": 8,
                          "rir": 1,
                          "restSeconds": 150
                        },
                        {
                          "programExerciseId": %d,
                          "exerciseId": %d,
                          "sets": 3,
                          "repsMin": 10,
                          "repsMax": 15,
                          "rir": 2,
                          "restSeconds": 75
                        }
                      ]
                    },
                    {
                      "dayIndex": 3,
                      "name": "Day 3 - Chest Pump",
                      "focusMuscles": ["Chest"],
                      "exercises": [
                        {
                          "exerciseId": %d,
                          "sets": 3,
                          "repsMin": 12,
                          "repsMax": 15,
                          "rir": 2,
                          "restSeconds": 60
                        }
                      ]
                    }
                  ]
                }
                """.formatted(
                day2Id, day2.get("exercises").get(0).get("id").asLong(), day2.get("exercises").get(0).get("exerciseId").asLong(),
                day1Id, pressProgramExId, pressCatalogExId, rowProgramExId, catalogFlyId,
                catalogFlyId
        );

        mockMvc.perform(post("/api/programs/" + programId + "/edits/preview")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(previewPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.baseVersionNumber").value(1))
                .andExpect(jsonPath("$.proposedVersionNumber").value(2))
                .andExpect(jsonPath("$.diff.daysAdded").value(1))
                .andExpect(jsonPath("$.diff.daysRenamed").value(2))
                .andExpect(jsonPath("$.diff.daysReordered").value(2))
                .andExpect(jsonPath("$.diff.exercisesReplaced").value(1))
                .andExpect(jsonPath("$.diff.exercisesAdded").value(1))
                .andExpect(jsonPath("$.diff.prescriptionChanges").value(1))
                .andExpect(jsonPath("$.weeklyVolumeSets.chest").value(15));

        // Preview did not create v2 yet
        mockMvc.perform(get("/api/programs/" + programId)
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentVersionNumber").value(1));

        // Cross-user access is forbidden
        mockMvc.perform(post("/api/programs/" + programId + "/edits")
                        .header("Authorization", "Bearer " + stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(previewPayload))
                .andExpect(status().isForbidden());

        // Save valid edit -> creates v2, updates daysPerWeek = 3, records USER_EDIT provenance
        mockMvc.perform(post("/api/programs/" + programId + "/edits")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(previewPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentVersionNumber").value(2))
                .andExpect(jsonPath("$.daysPerWeek").value(3))
                .andExpect(jsonPath("$.version.versionNumber").value(2))
                .andExpect(jsonPath("$.version.origin").value("USER_EDIT"))
                .andExpect(jsonPath("$.version.days", hasSize(3)))
                // Unchanged press kept rich AI metadata
                .andExpect(jsonPath("$.version.days[1].exercises[0].exerciseName").value("Program Bench Press"))
                .andExpect(jsonPath("$.version.days[1].exercises[0].imageUrl").value("https://example.com/press.png"))
                .andExpect(jsonPath("$.version.days[1].exercises[0].tempo").value("2-0-2"))
                // Replaced exercise resolved catalog metadata
                .andExpect(jsonPath("$.version.days[1].exercises[1].exerciseName").value("Incline Dumbbell Fly"))
                .andExpect(jsonPath("$.version.days[1].exercises[1].equipment").value("DUMBBELL"))
                .andExpect(jsonPath("$.version.days[1].exercises[1].matched").value("catalog"))
                .andExpect(jsonPath("$.versions", hasSize(2)));

        // Version 1 remains immutable and AI_GENERATED
        mockMvc.perform(get("/api/programs/" + programId + "/versions/1")
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origin").value("AI_GENERATED"))
                .andExpect(jsonPath("$.days", hasSize(2)))
                .andExpect(jsonPath("$.days[0].name").value("Day 1 - Upper"))
                .andExpect(jsonPath("$.days[0].exercises[1].exerciseName").value("Program Cable Row"));

        // Adaptation history records USER_EDIT origin
        mockMvc.perform(get("/api/programs/" + programId + "/adaptations")
                        .header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].origin").value("USER_EDIT"))
                .andExpect(jsonPath("$[0].fromVersion").value(1))
                .andExpect(jsonPath("$[0].toVersion").value(2));

        // Stale baseVersionNumber (1 instead of 2) returns HTTP 409 Conflict
        mockMvc.perform(post("/api/programs/" + programId + "/edits")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(previewPayload))
                .andExpect(status().isConflict());

        // Invalid edit (empty days) on v2 returns HTTP 400 and does not bump version
        String invalidPayload = """
                {
                  "baseVersionNumber": 2,
                  "days": []
                }
                """;
        mockMvc.perform(post("/api/programs/" + programId + "/edits")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].code").value("EMPTY_PROGRAM"));

        // Save removing Day 3 updates daysPerWeek back to 2 (v3)
        String removeDayPayload = """
                {
                  "baseVersionNumber": 2,
                  "notes": "Trimmed back to 2 days",
                  "days": [
                    {
                      "dayIndex": 1,
                      "name": "Day 1 - Upper Only",
                      "exercises": [
                        {
                          "exerciseId": %d,
                          "sets": 4,
                          "repsMin": 8,
                          "repsMax": 12,
                          "rir": 2,
                          "restSeconds": 90
                        }
                      ]
                    },
                    {
                      "dayIndex": 2,
                      "name": "Day 2 - Back Only",
                      "exercises": [
                        {
                          "exerciseId": %d,
                          "sets": 4,
                          "repsMin": 8,
                          "repsMax": 12,
                          "rir": 2,
                          "restSeconds": 90
                        }
                      ]
                    }
                  ]
                }
                """.formatted(pressCatalogExId, rowCatalogExId);

        mockMvc.perform(post("/api/programs/" + programId + "/edits")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(removeDayPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentVersionNumber").value(3))
                .andExpect(jsonPath("$.daysPerWeek").value(2))
                .andExpect(jsonPath("$.version.origin").value("USER_EDIT"));
    }
}
