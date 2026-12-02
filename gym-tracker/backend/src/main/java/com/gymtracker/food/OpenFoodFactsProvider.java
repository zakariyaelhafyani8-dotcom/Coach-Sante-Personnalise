package com.gymtracker.food;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.nutrition.NutritionBasis;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class OpenFoodFactsProvider implements ExternalFoodProvider {

    public static final String PROVIDER_NAME = "OPEN_FOOD_FACTS";
    private static final String FIELDS = "code,product_name,product_name_en,product_name_fr,generic_name,brands,categories,quantity,serving_size,serving_quantity,nutrition_data_per,nutriments,image_url";

    private final RestClient restClient;
    private final OpenFoodFactsProperties properties;
    private final ObjectMapper objectMapper;

    public OpenFoodFactsProvider(@Qualifier("openFoodFactsRestClient") RestClient restClient,
                                 OpenFoodFactsProperties properties,
                                 ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public boolean isEnabled() {
        return properties.isEnabled();
    }

    @Override
    public List<ExternalFoodDto> search(String query, Pageable pageable) {
        requireEnabled();
        if (query == null || query.isBlank()) {
            return List.of();
        }
        int pageNumber = Math.max(0, pageable.getPageNumber());
        int pageSize = Math.min(properties.getMaxResults(), Math.max(1, pageable.getPageSize()));
        URI base = URI.create(stripTrailingSlash(properties.getBaseUrl()));
        try {
            JsonNode response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme(base.getScheme())
                            .host(base.getHost())
                            .port(base.getPort())
                            .path(base.getPath())
                            .path("/cgi/search.pl")
                            .queryParam("search_terms", query.trim())
                            .queryParam("search_simple", "1")
                            .queryParam("action", "process")
                            .queryParam("json", "1")
                            .queryParam("page", pageNumber + 1)
                            .queryParam("page_size", pageSize)
                            .queryParam("fields", FIELDS)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode products = response != null ? response.path("products") : null;
            List<ExternalFoodDto> results = new ArrayList<>();
            if (products != null && products.isArray()) {
                for (JsonNode product : products) {
                    ExternalFoodDto dto = mapProduct(product, base);
                    if (dto != null) {
                        results.add(dto);
                    }
                }
            }
            return results;
        } catch (RestClientException ex) {
            throw providerError(ex);
        } catch (IllegalArgumentException ex) {
            throw new ExternalFoodProviderException(PROVIDER_NAME, "Open Food Facts returned an invalid response", ex);
        }
    }

    @Override
    public Optional<ExternalFoodDto> findByBarcode(String barcode) {
        requireEnabled();
        String normalized = normalizeBarcode(barcode);
        if (normalized == null) {
            return Optional.empty();
        }
        URI base = URI.create(stripTrailingSlash(properties.getBaseUrl()));
        try {
            JsonNode response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme(base.getScheme())
                            .host(base.getHost())
                            .port(base.getPort())
                            .path(base.getPath())
                            .path("/api/v2/product/" + normalized + ".json")
                            .queryParam("fields", FIELDS)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null || response.path("status").asInt(0) == 0 || !response.path("product").isObject()) {
                return Optional.empty();
            }
            ExternalFoodDto dto = mapProduct(response.path("product"), base);
            return Optional.ofNullable(dto);
        } catch (HttpStatusCodeException ex) {
            if (ex.getStatusCode().value() == 404) {
                return Optional.empty();
            }
            throw providerError(ex);
        } catch (RestClientException ex) {
            throw providerError(ex);
        } catch (IllegalArgumentException ex) {
            throw new ExternalFoodProviderException(PROVIDER_NAME, "Open Food Facts returned an invalid response", ex);
        }
    }

    private ExternalFoodDto mapProduct(JsonNode product, URI base) {
        if (product == null || !product.isObject()) {
            return null;
        }
        String barcode = normalizeBarcode(text(product, "code"));
        String externalId = barcode != null ? barcode : text(product, "id");
        String name = firstText(product, "product_name", "product_name_en", "product_name_fr", "generic_name");
        if (name == null || name.isBlank()) {
            return null;
        }
        String brand = text(product, "brands");
        String category = text(product, "categories");
        String referenceUnit = referenceUnit(text(product, "nutrition_data_per"));
        NutritionBasis basis = nutritionBasis(text(product, "nutrition_data_per"), product.path("nutriments"));
        JsonNode nutrimentsNode = product.path("nutriments");
        Map<String, Object> nutriments = nutrimentsNode.isObject()
                ? objectMapper.convertValue(nutrimentsNode, Map.class)
                : Map.of();
        FoodNutrition nutrition = FoodNutritionNormalizer.normalize(nutriments, basis);
        String servingLabel = text(product, "serving_size");
        Double servingAmount = number(product, "serving_quantity");
        String sourceUrl = barcode != null
                ? stripTrailingSlash(base.toString()) + "/product/" + barcode
                : null;
        List<String> missing = missingFields(name, brand, barcode, nutrition, basis);

        return new ExternalFoodDto(
                PROVIDER_NAME,
                externalId,
                name.trim(),
                text(product, "generic_name"),
                brand != null && !brand.isBlank() ? brand.trim() : null,
                barcode,
                category != null && !category.isBlank() ? category.trim() : null,
                basis,
                referenceUnit,
                nutrition,
                servingLabel != null && !servingLabel.isBlank() ? servingLabel.trim() : null,
                servingAmount,
                sourceUrl,
                missing,
                false
        );
    }

    private List<String> missingFields(String name, String brand, String barcode, FoodNutrition nutrition, NutritionBasis basis) {
        List<String> missing = new ArrayList<>();
        if (name == null || name.isBlank()) missing.add("name");
        if (brand == null || brand.isBlank()) missing.add("brand");
        if (barcode == null) missing.add("barcode");
        if (basis == NutritionBasis.UNKNOWN) missing.add("nutritionBasis");
        if (nutrition.kcal() == null) missing.add("calories");
        if (nutrition.proteinG() == null) missing.add("protein");
        if (nutrition.carbohydratesG() == null) missing.add("carbohydrates");
        if (nutrition.fatG() == null) missing.add("fat");
        if (nutrition.fiberG() == null) missing.add("fiber");
        return missing;
    }

    private NutritionBasis nutritionBasis(String per, JsonNode nutriments) {
        String value = per != null ? per.trim().toLowerCase() : "";
        if (value.contains("100ml")) return NutritionBasis.PER_100_ML;
        if (value.contains("100g")) return NutritionBasis.PER_100_G;
        if (value.contains("serving")) return NutritionBasis.PER_SERVING;
        if (nutriments.has("energy-kcal_100g") || nutriments.has("proteins_100g") || nutriments.has("carbohydrates_100g")) {
            return NutritionBasis.PER_100_G;
        }
        if (nutriments.has("energy-kcal_serving") || nutriments.has("proteins_serving")) {
            return NutritionBasis.PER_SERVING;
        }
        return NutritionBasis.UNKNOWN;
    }

    private String referenceUnit(String per) {
        return per != null && per.toLowerCase().contains("ml") ? "ml" : "g";
    }

    private String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = text(node, field);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() && value.isTextual() ? value.asText() : null;
    }

    private Double number(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        try {
            double parsed = value.isNumber() ? value.doubleValue() : Double.parseDouble(value.asText().trim());
            return Double.isFinite(parsed) && parsed >= 0 ? parsed : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String normalizeBarcode(String barcode) {
        if (barcode == null || barcode.isBlank()) {
            return null;
        }
        String digits = barcode.trim().replaceAll("[^0-9]", "");
        return digits.length() >= 8 && digits.length() <= 14 ? digits : null;
    }

    private String stripTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new ExternalFoodProviderException(PROVIDER_NAME, "Open Food Facts provider is disabled");
        }
    }

    private ExternalFoodProviderException providerError(RestClientException ex) {
        Integer status = ex instanceof HttpStatusCodeException http ? http.getStatusCode().value() : null;
        if (status != null && status == 429) {
            return new ExternalFoodProviderException(PROVIDER_NAME, status, "Open Food Facts rate limit reached", ex);
        }
        return new ExternalFoodProviderException(PROVIDER_NAME, status, "Open Food Facts is unavailable or returned an invalid response", ex);
    }

}
