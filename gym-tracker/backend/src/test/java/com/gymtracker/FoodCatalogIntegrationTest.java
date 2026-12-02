package com.gymtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.dto.RegisterRequest;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.NutritionBasis;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FoodCatalogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FoodItemRepository foodItemRepository;

    @MockBean
    private AiServiceClient aiServiceClient;

    @Test
    void customFoodCrudValidationDuplicateAndIsolation() throws Exception {
        String owner = registerAndGetToken("food-owner@test.com", "Food Owner");
        String stranger = registerAndGetToken("food-stranger@test.com", "Food Stranger");

        String custom = """
                {
                  "name": "Pâte de fèves maison",
                  "brand": "Maison",
                  "category": "legumes",
                  "referenceUnit": "g",
                  "nutritionBasis": "PER_100_G",
                  "calories": 180,
                  "proteinG": 10,
                  "carbohydratesG": 12,
                  "fatG": 5,
                  "fiberG": 8,
                  "sugarG": 1,
                  "saturatedFatG": 0,
                  "sodiumMg": 300,
                  "servingLabel": "1 soupe",
                  "servingAmount": 150
                }
                """;

        MvcResult created = mockMvc.perform(post("/api/foods/custom")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(custom))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Pâte de fèves maison"))
                .andExpect(jsonPath("$.sourceType").value("CUSTOM"))
                .andExpect(jsonPath("$.nutritionBasis").value("PER_100_G"))
                .andExpect(jsonPath("$.caloriesPer100g").value(180))
                .andExpect(jsonPath("$.proteinPer100g").value(10))
                .andExpect(jsonPath("$.servingGrams").value(150))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/foods/custom").header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/foods/" + id).header("Authorization", "Bearer " + stranger))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/foods/custom")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(custom))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/foods/custom")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(custom.replace("Pâte de fèves maison", "Pâte de fèves maison").replace("\"calories\": 180", "\"calories\": -1")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/foods/custom/" + id)
                        .header("Authorization", "Bearer " + stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(custom))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/foods/custom/" + id)
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(custom.replace("Pâte de fèves maison", "Fèves maison")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Fèves maison"));

        mockMvc.perform(delete("/api/foods/custom/" + id).header("Authorization", "Bearer " + stranger))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/foods/custom/" + id).header("Authorization", "Bearer " + owner))
                .andExpect(status().isNoContent());
    }

    @Test
    void globalCatalogSearchFiltersPaginationAndLegacyEndpoint() throws Exception {
        String token = registerAndGetToken("catalog@test.com", "Catalog");
        FoodItem pear = food("pear-global", "Poire", "fruit", "Famille", null);
        FoodItem apple = food("apple-global", "Pomme", "fruit", "Famille", null);
        apple.setBarcode("11111111");
        foodItemRepository.save(pear);
        foodItemRepository.save(apple);

        mockMvc.perform(get("/api/foods")
                        .header("Authorization", "Bearer " + token)
                        .param("search", "pom")
                        .param("category", "fruit")
                        .param("brand", "Famille")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Pomme"))
                .andExpect(jsonPath("$.content[0].caloriesPer100g").value(50));

        mockMvc.perform(get("/api/foods/barcode/11111111").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pomme"));

        mockMvc.perform(get("/api/foods/search").header("Authorization", "Bearer " + token).param("query", "Poire"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Poire"));

        mockMvc.perform(get("/api/nutrition/foods").header("Authorization", "Bearer " + token).param("search", "Pomme"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Pomme"));

        mockMvc.perform(get("/api/foods").param("search", "Pomme"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mlCatalogImportRequiresAdminRole() throws Exception {
        String token = registerAndGetToken("not-admin@test.com", "Not Admin");
        mockMvc.perform(post("/api/foods/admin/import-ml")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dryRun\":true,\"page\":0,\"size\":10}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void cannotModifyGlobalCatalogAsCustomFood() throws Exception {
        String token = registerAndGetToken("global@test.com", "Global");
        FoodItem global = foodItemRepository.save(food("global-food", "Global", "OTHER", null, null));

        mockMvc.perform(put("/api/foods/custom/" + global.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hack\",\"referenceUnit\":\"g\",\"nutritionBasis\":\"UNKNOWN\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/foods/custom/" + global.getId()).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    private FoodItem food(String slug, String name, String category, String brand, Long ownerUserId) {
        FoodItem food = new FoodItem();
        food.setSlug(slug);
        food.setName(name);
        food.setCategory(category);
        food.setBrand(brand);
        food.setKcal(50.0);
        food.setReferenceUnit("g");
        food.setNutritionBasis(NutritionBasis.PER_100_G);
        food.setSourceType(ownerUserId == null ? FoodSourceType.INTERNAL : FoodSourceType.CUSTOM);
        food.setOwnerUserId(ownerUserId);
        return food;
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
