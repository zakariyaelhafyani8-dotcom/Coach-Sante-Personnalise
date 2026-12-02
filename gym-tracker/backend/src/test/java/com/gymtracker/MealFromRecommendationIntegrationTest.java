package com.gymtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.MealItem;
import com.gymtracker.nutrition.MealItemRepository;
import com.gymtracker.nutrition.NutritionBasis;
import com.gymtracker.nutrition.NutritionPlan;
import com.gymtracker.nutrition.NutritionPlanRepository;
import com.gymtracker.dto.RegisterRequest;
import com.gymtracker.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MealFromRecommendationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private FoodItemRepository foodItemRepository;
    @Autowired private NutritionPlanRepository nutritionPlanRepository;
    @Autowired private MealItemRepository mealItemRepository;
    @Autowired private UserService userService;
    @MockBean private AiServiceClient aiServiceClient;

    @Test
    void conversionRequiresConfirmationPlanOwnershipExplicitQuantitiesAndPreventsDuplicates() throws Exception {
        String token = registerAndGetToken("recommendation@test.com", "Recommendation");
        String other = registerAndGetToken("other-recommendation@test.com", "Other");

        FoodItem food = new FoodItem();
        food.setSlug("recommended-chicken");
        food.setName("Chicken");
        food.setReferenceUnit("g");
        food.setNutritionBasis(NutritionBasis.PER_100_G);
        food.setSourceType(FoodSourceType.INTERNAL);
        food.setKcal(165.0);
        food.setProteinG(31.0);
        food.setCarbsG(0.0);
        food.setFatG(3.6);
        food = foodItemRepository.save(food);

        NutritionPlan plan = new NutritionPlan();
        plan.setUser(userService.getUserByEmail("recommendation@test.com"));
        plan.setTitle("Plan");
        plan.setGoal("muscle_gain");
        plan.setPlanType("DAILY");
        plan.setDaysCount(1);
        plan = nutritionPlanRepository.save(plan);

        MealItem item = new MealItem();
        item.setNutritionPlan(plan);
        item.setFoodItem(food);
        item.setFoodName("Chicken");
        item.setMealType("LUNCH");
        item.setServings(1.0);
        item.setKcal(165.0);
        item.setProteinG(31.0);
        item.setCarbsG(0.0);
        item.setFatG(3.6);
        item = mealItemRepository.save(item);

        String valid = """
                {"confirmed":true,"recommendationId":%d,"mealDate":"2026-12-01","mealType":"LUNCH",
                 "entries":[{"mealItemId":%d,"foodId":%d,"quantity":150,"unit":"g"}]}
                """.formatted(plan.getId(), item.getId(), food.getId());

        mockMvc.perform(post("/api/nutrition/meals/from-recommendation").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid.replace("\"confirmed\":true", "\"confirmed\":false")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/nutrition/meals/from-recommendation").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid.replace(",\"quantity\":150", "")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/nutrition/meals/from-recommendation").header("Authorization", "Bearer " + other)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/nutrition/meals/from-recommendation").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceNutritionPlanId").value(plan.getId()))
                .andExpect(jsonPath("$.entries[0].sourceMealItemId").value(item.getId()))
                .andExpect(jsonPath("$.totals.calories").value(247.5));

        mockMvc.perform(post("/api/nutrition/meals/from-recommendation").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid.replace("\"recommendationId\"", "\"planId\"")))
                .andExpect(status().isConflict());
    }

    private String registerAndGetToken(String email, String fullName) throws Exception {
        RegisterRequest reg = new RegisterRequest();
        reg.setEmail(email);
        reg.setPassword("secret123");
        reg.setFullName(fullName);
        reg.setAge(29);
        reg.setGender("OTHER");
        reg.setHeightCm(175.0);
        reg.setWeightKg(75.0);
        reg.setTargetWeightKg(75.0);
        reg.setFitnessGoal("MAINTENANCE");
        reg.setExperienceLevel("INTERMEDIATE");

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
