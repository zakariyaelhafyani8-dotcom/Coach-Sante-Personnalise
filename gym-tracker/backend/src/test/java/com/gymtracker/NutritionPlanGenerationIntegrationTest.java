package com.gymtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.ai.AiDtos;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NutritionPlanGenerationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiServiceClient aiServiceClient;

    @Test
    void generatesWeeklyNutritionPlanThroughBackend() throws Exception {
        String token = registerAndGetToken("nutrition-plan@test.com", "Nutrition Plan");
        AiDtos.NutritionPlanRecResponseDto response = new AiDtos.NutritionPlanRecResponseDto();
        response.setGeneratorVersion("1.0.0");
        response.setPlanType("weekly");
        response.setDaysCount(7);
        response.setTitle("7-Day Muscle Gain Nutrition Plan");
        response.setGoal("muscle_gain");
        response.setInferred(false);
        response.setDiet("vegetarian");
        response.setTargetDailyCalories(2800);
        response.setAverageDailyCalories(2750.0);
        response.setDays(List.of(new AiDtos.NutritionDayRecDto()));
        response.setAssumptions(List.of("Estimated TDEE from profile."));

        when(aiServiceClient.generateNutritionPlan(anyMap())).thenReturn(response);

        mockMvc.perform(post("/api/nutrition/plans/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "planType": "weekly",
                                  "goal": "muscle_gain",
                                  "diet": "vegetarian",
                                  "mealsPerDay": 4,
                                  "dailyCalories": 2800
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planType").value("weekly"))
                .andExpect(jsonPath("$.daysCount").value(7))
                .andExpect(jsonPath("$.title").value("7-Day Muscle Gain Nutrition Plan"))
                .andExpect(jsonPath("$.targetDailyCalories").value(2800))
                .andExpect(jsonPath("$.assumptions[0]").value("Estimated TDEE from profile."));

        ArgumentCaptor<Map<String, Object>> bodyCaptor = ArgumentCaptor.forClass(Map.class);
        verify(aiServiceClient).generateNutritionPlan(bodyCaptor.capture());
        Map<String, Object> body = bodyCaptor.getValue();
        assertEquals("weekly", body.get("plan_type"));
        assertEquals("muscle_gain", body.get("goal"));
        assertEquals("vegetarian", body.get("diet"));
        assertEquals(4, body.get("meals_per_day"));
        assertEquals(2800, body.get("daily_calories"));
        assertNotNull(body.get("profile"));
    }

    @Test
    void savingWeeklyPlanPreservesDayIndexAndDaysCount() throws Exception {
        String token = registerAndGetToken("nutrition-save@test.com", "Nutrition Save");
        String body = """
                {
                  "title": "Plan semaine",
                  "goal": "muscle_gain",
                  "diet": "vegan",
                  "dailyCalories": 2500,
                  "planType": "WEEKLY",
                  "daysCount": 7,
                  "meals": [{
                    "foodName": "Riz",
                    "mealType": "LUNCH",
                    "dayIndex": 7,
                    "kcal": 600,
                    "proteinG": 12,
                    "carbsG": 110,
                    "fatG": 5
                  }]
                }
                """;

        mockMvc.perform(post("/api/nutrition/plans")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planType").value("WEEKLY"))
                .andExpect(jsonPath("$.daysCount").value(7))
                .andExpect(jsonPath("$.meals[0].dayIndex").value(7))
                .andExpect(jsonPath("$.meals[0].mealType").value("LUNCH"));
    }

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
}
