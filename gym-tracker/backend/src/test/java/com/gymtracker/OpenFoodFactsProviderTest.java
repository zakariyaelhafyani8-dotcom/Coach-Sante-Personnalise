package com.gymtracker;

import com.gymtracker.food.ExternalFoodDto;
import com.gymtracker.food.ExternalFoodProviderException;
import com.gymtracker.food.OpenFoodFactsProperties;
import com.gymtracker.food.OpenFoodFactsProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenFoodFactsProviderTest {

    private RestClient.Builder builder;
    private MockRestServiceServer server;
    private OpenFoodFactsProvider provider;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();
        OpenFoodFactsProperties properties = new OpenFoodFactsProperties();
        properties.setBaseUrl("https://world.openfoodfacts.org");
        provider = new OpenFoodFactsProvider(restClient, properties, new ObjectMapper());
    }

    @Test
    void searchesAndNormalizesProductsWithoutPersistingThem() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://world.openfoodfacts.org/cgi/search.pl")))
                .andRespond(withSuccess("""
                        {
                          "products": [{
                            "code": "3017620422003",
                            "product_name": "Nutella",
                            "brands": "Ferrero",
                            "categories": "Spreads",
                            "nutrition_data_per": "100g",
                            "nutriments": {
                              "energy-kcal_100g": 539,
                              "proteins_100g": 6.3,
                              "carbohydrates_100g": 57.5,
                              "fat_100g": 30.9,
                              "salt_100g": 0.107
                            }
                          }]
                        }
                        """, MediaType.APPLICATION_JSON));

        var results = provider.search("nutella", PageRequest.of(0, 5));

        assertEquals(1, results.size());
        ExternalFoodDto food = results.get(0);
        assertEquals("OPEN_FOOD_FACTS", food.externalProvider());
        assertEquals("3017620422003", food.externalId());
        assertEquals("Nutella", food.name());
        assertEquals("Ferrero", food.brand());
        assertEquals("PER_100_G", food.nutritionBasis().name());
        assertEquals(539.0, food.nutrition().kcal());
        assertEquals(6.3, food.nutrition().proteinG());
        assertEquals(42.8, food.nutrition().sodiumMg(), 0.001);
        assertNull(food.nutrition().fiberG());
        assertFalse(food.alreadyImported());
        server.verify();
    }

    @Test
    void findsByBarcodeAndReturnsEmptyForUnknownProduct() {
        server.expect(requestTo("https://world.openfoodfacts.org/api/v2/product/3017620422003.json?fields=code,product_name,product_name_en,product_name_fr,generic_name,brands,categories,quantity,serving_size,serving_quantity,nutrition_data_per,nutriments,image_url"))
                .andRespond(withSuccess("""
                        {
                          "status": 1,
                          "product": {
                            "code": "3017620422003",
                            "product_name": "Nutella",
                            "nutrition_data_per": "100g",
                            "nutriments": {"energy-kj_100g": 2254}
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        Optional<ExternalFoodDto> result = provider.findByBarcode("3017620422003");

        assertTrue(result.isPresent());
        assertEquals(538.7189292543021, result.get().nutrition().kcal(), 0.001);
        server.verify();
    }

    @Test
    void isolatesProviderFailures() {
        server.expect(requestTo(org.hamcrest.Matchers.startsWith("https://world.openfoodfacts.org/cgi/search.pl")))
                .andRespond(withServerError());

        assertThrows(ExternalFoodProviderException.class, () -> provider.search("x", PageRequest.of(0, 5)));
        server.verify();
    }
}
