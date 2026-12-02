package com.gymtracker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.dto.RegisterRequest;
import com.gymtracker.foodtracking.FoodEntryRepository;
import com.gymtracker.foodtracking.MealLogRepository;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.NutritionBasis;
import com.gymtracker.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FoodTrackingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private FoodItemRepository foodItemRepository;
    @Autowired private MealLogRepository mealLogRepository;
    @Autowired private FoodEntryRepository foodEntryRepository;
    @Autowired private UserRepository userRepository;

    @MockBean private AiServiceClient aiServiceClient;

    @Test
    void realMealFlowSnapshotsSummaryGoalsHistoryAndIsolation() throws Exception {
        String token = registerAndGetToken("tracking@test.com", "Tracking");
        FoodItem food = foodItemRepository.save(food("tracking-chicken", "Chicken", NutritionBasis.PER_100_G, 165.0, 31.0, 0.0, 3.6, null));

        MvcResult mealResult = mockMvc.perform(post("/api/nutrition/meals")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mealType":"LUNCH","mealDate":"2026-12-01","mealTime":"12:30","notes":"test","entries":[]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mealType").value("LUNCH"))
                .andExpect(jsonPath("$.entries", hasSize(0)))
                .andReturn();
        long mealId = objectMapper.readTree(mealResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult entryResult = mockMvc.perform(post("/api/nutrition/meals/" + mealId + "/entries")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"foodId\":" + food.getId() + ",\"quantity\":150,\"unit\":\"g\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.calories").value(247.5))
                .andExpect(jsonPath("$.proteinG").value(46.5))
                .andExpect(jsonPath("$.carbohydratesG").value(0))
                .andExpect(jsonPath("$.fatG").value(5.4))
                .andExpect(jsonPath("$.originalQuantity").value(150))
                .andExpect(jsonPath("$.originalUnit").value("g"))
                .andExpect(jsonPath("$.nutritionBasis").value("PER_100_G"))
                .andExpect(jsonPath("$.nutritionSnapshot.nutrientsPerReference.calories").value(165))
                .andReturn();
        JsonNode originalEntry = objectMapper.readTree(entryResult.getResponse().getContentAsString());
        long entryId = originalEntry.get("id").asLong();
        String originalSnapshot = originalEntry.get("nutritionSnapshot").toString();

        mockMvc.perform(put("/api/nutrition/goals")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dailyCalories\":2000,\"proteinGoal\":140,\"carbohydrateGoal\":250,\"fatGoal\":70,\"fiberGoal\":30,\"effectiveFrom\":\"2026-01-01\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyCalories").value(2000))
                .andExpect(jsonPath("$.proteinGoal").value(140));

        mockMvc.perform(get("/api/nutrition/daily-summary")
                        .header("Authorization", "Bearer " + token)
                        .param("date", "2026-12-01")
                        .param("timezone", "Europe/Paris"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-12-01"))
                .andExpect(jsonPath("$.timezone").value("Europe/Paris"))
                .andExpect(jsonPath("$.calories.consumed").value(247.5))
                .andExpect(jsonPath("$.calories.target").value(2000))
                .andExpect(jsonPath("$.calories.remaining").value(1752.5))
                .andExpect(jsonPath("$.proteinG.consumed").value(46.5))
                .andExpect(jsonPath("$.mealCount").value(1))
                .andExpect(jsonPath("$.entryCount").value(1))
                .andExpect(jsonPath("$.hasPartialNutritionData").value(true));

        food.setKcal(999.0);
        foodItemRepository.save(food);

        MvcResult beforeUpdate = mockMvc.perform(get("/api/nutrition/meals/" + mealId + "/entries/" + entryId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calories").value(247.5))
                .andReturn();
        JsonNode beforeUpdateJson = objectMapper.readTree(beforeUpdate.getResponse().getContentAsString());
        assertEquals(originalSnapshot, beforeUpdateJson.get("nutritionSnapshot").toString());

        mockMvc.perform(put("/api/nutrition/meals/" + mealId + "/entries/" + entryId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":300,\"unit\":\"g\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calories").value(495))
                .andExpect(jsonPath("$.proteinG").value(93))
                .andExpect(jsonPath("$.fatG").value(10.8))
                .andExpect(jsonPath("$.nutritionSnapshot.nutrientsPerReference.calories").value(165));

        mockMvc.perform(get("/api/nutrition/history")
                        .header("Authorization", "Bearer " + token)
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-01")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].mealCount").value(1))
                .andExpect(jsonPath("$.content[0].entryCount").value(1))
                .andExpect(jsonPath("$.content[0].calories").value(495));

        String stranger = registerAndGetToken("stranger-tracking@test.com", "Stranger");
        mockMvc.perform(get("/api/nutrition/meals/" + mealId).header("Authorization", "Bearer " + stranger))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/nutrition/meals/" + mealId + "/entries/" + entryId)
                        .header("Authorization", "Bearer " + stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1,\"unit\":\"g\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/nutrition/meals/" + mealId + "/entries")
                        .header("Authorization", "Bearer " + stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"foodId\":" + food.getId() + ",\"quantity\":1,\"unit\":\"g\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/nutrition/meals/" + mealId + "/entries/" + entryId)
                        .header("Authorization", "Bearer " + stranger))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/nutrition/meals/" + mealId).header("Authorization", "Bearer " + stranger))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/nutrition/meals/" + mealId + "/entries/" + entryId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/nutrition/meals/" + mealId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        assertTrue(mealLogRepository.findById(mealId).isEmpty());
        assertTrue(foodEntryRepository.findByMealLogIdOrderByIdAsc(mealId).isEmpty());
    }

    @Test
    void atomicCreateMealWithEntriesAndMultipleSameTypeMeals() throws Exception {
        String token = registerAndGetToken("atomic@test.com", "Atomic");
        FoodItem food = foodItemRepository.save(food("atomic-food", "Food", NutritionBasis.PER_100_G, 100.0, 1.0, 1.0, 1.0, null));
        String body = """
                {"mealType":"SNACK","mealDate":"2026-12-02","entries":[
                  {"foodId":%d,"quantity":50,"unit":"g"},
                  {"foodId":%d,"quantity":50,"unit":"g"}
                ]}
                """.formatted(food.getId(), food.getId());

        mockMvc.perform(post("/api/nutrition/meals").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.entries", hasSize(2)))
                .andExpect(jsonPath("$.totals.calories").value(100));

        mockMvc.perform(post("/api/nutrition/meals").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mealType\":\"SNACK\",\"mealDate\":\"2026-12-02\",\"entries\":[]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/nutrition/meals").header("Authorization", "Bearer " + token)
                        .param("date", "2026-12-02").param("mealType", "SNACK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void unknownNutritionIsNotZeroAndPartialDataIsSignaled() throws Exception {
        String token = registerAndGetToken("unknown@test.com", "Unknown");
        FoodItem unknown = foodItemRepository.save(food("unknown-food", "Unknown", NutritionBasis.UNKNOWN, null, null, null, null, null));
        mockMvc.perform(post("/api/nutrition/meals").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mealType\":\"DINNER\",\"mealDate\":\"2026-12-03\",\"entries\":[{\"foodId\":" + unknown.getId() + ",\"quantity\":100,\"unit\":\"g\"}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totals.calories").value(nullValue()));

        mockMvc.perform(get("/api/nutrition/daily-summary").header("Authorization", "Bearer " + token)
                        .param("date", "2026-12-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calories.consumed").value(nullValue()))
                .andExpect(jsonPath("$.hasPartialNutritionData").value(true));
    }

    @Test
    void customFoodFromAnotherUserCannotBeTracked() throws Exception {
        String owner = registerAndGetToken("custom-owner@test.com", "Owner");
        String stranger = registerAndGetToken("custom-stranger@test.com", "Stranger");
        long ownerId = userRepository.findByEmail("custom-owner@test.com").orElseThrow().getId();
        FoodItem custom = food("custom-private", "Private", NutritionBasis.PER_100_G, 100.0, 1.0, 1.0, 1.0, null);
        custom.setSourceType(FoodSourceType.CUSTOM);
        custom.setOwnerUserId(ownerId);
        custom = foodItemRepository.save(custom);

        MvcResult meal = mockMvc.perform(post("/api/nutrition/meals").header("Authorization", "Bearer " + stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mealType\":\"BREAKFAST\",\"mealDate\":\"2026-12-01\",\"entries\":[]}"))
                .andExpect(status().isCreated())
                .andReturn();
        long mealId = objectMapper.readTree(meal.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/nutrition/meals/" + mealId + "/entries").header("Authorization", "Bearer " + stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"foodId\":" + custom.getId() + ",\"quantity\":100,\"unit\":\"g\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedFoodTrackingIsRejected() throws Exception {
        mockMvc.perform(post("/api/nutrition/meals").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mealType\":\"SNACK\",\"mealDate\":\"2026-12-01\",\"entries\":[]}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidQuantityAndUnitAreRejected() throws Exception {
        String token = registerAndGetToken("invalid@test.com", "Invalid");
        FoodItem food = foodItemRepository.save(food("invalid-food", "Food", NutritionBasis.PER_100_G, 100.0, 1.0, 1.0, 1.0, null));
        MvcResult meal = mockMvc.perform(post("/api/nutrition/meals").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mealType\":\"SNACK\",\"mealDate\":\"2026-12-01\",\"entries\":[]}"))
                .andExpect(status().isCreated())
                .andReturn();
        long mealId = objectMapper.readTree(meal.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/nutrition/meals/" + mealId + "/entries").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"foodId\":" + food.getId() + ",\"quantity\":0,\"unit\":\"g\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/nutrition/meals/" + mealId + "/entries").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"foodId\":" + food.getId() + ",\"quantity\":1,\"unit\":\"cup\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/nutrition/meals/" + mealId + "/entries").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"foodId\":" + food.getId() + ",\"quantity\":1,\"unit\":\"ml\"}"))
                .andExpect(status().isBadRequest());
    }

    private FoodItem food(String slug, String name, NutritionBasis basis,
                          Double kcal, Double protein, Double carbs, Double fat, Double serving) {
        FoodItem food = new FoodItem();
        food.setSlug(slug);
        food.setName(name);
        food.setCategory("OTHER");
        food.setReferenceUnit("g");
        food.setNutritionBasis(basis);
        food.setSourceType(FoodSourceType.INTERNAL);
        food.setKcal(kcal);
        food.setProteinG(protein);
        food.setCarbsG(carbs);
        food.setFatG(fat);
        food.setServingG(serving);
        return food;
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
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
