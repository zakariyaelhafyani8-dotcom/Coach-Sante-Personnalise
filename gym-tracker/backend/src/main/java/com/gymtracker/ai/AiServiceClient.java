package com.gymtracker.ai;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service
public class AiServiceClient {

    private final RestClient restClient;
    private final AiClientProperties props;

    public AiServiceClient(RestClient aiRestClient, AiClientProperties props) {
        this.restClient = aiRestClient;
        this.props = props;
    }

    public AiDtos.ParsedRequestDto parseNlp(String text) {
        Map<String, Object> body = Map.of("text", text);
        return postWithRetry("nlp-service", props.getNlpUrl() + "/nlp/parse", body, AiDtos.ParsedRequestDto.class);
    }

    public AiDtos.ExerciseRecResponseDto recommendExercises(String request,
                                                             Map<String, Object> profile,
                                                             List<String> excludedEquipment,
                                                             List<String> excludedMuscles,
                                                             int topN,
                                                             double lambda) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("request", request);
        if (profile != null && !profile.isEmpty()) {
            body.put("profile", profile);
        }
        body.put("top_n", topN);
        body.put("lambda", lambda);
        body.put("excluded_equipment", excludedEquipment != null ? excludedEquipment : List.of());
        body.put("excluded_muscles", excludedMuscles != null ? excludedMuscles : List.of());

        return postWithRetry("exercise-service", props.getExerciseUrl() + "/recommendations", body, AiDtos.ExerciseRecResponseDto.class);
    }

    public AiDtos.ProgramTemplateDto generateProgram(Map<String, Object> body) {
        return postWithRetry(
                "exercise-service",
                props.getExerciseUrl() + "/programs/generate",
                body,
                AiDtos.ProgramTemplateDto.class
        );
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getNutritionFoods(int limit, int offset) {
        try {
            Map<String, Object> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(props.getNutritionUrl() + "/foods")
                            .queryParam("limit", Math.max(1, limit))
                            .queryParam("offset", Math.max(0, offset))
                            .build())
                    .retrieve()
                    .body(Map.class);
            return response != null ? response : Map.of();
        } catch (RuntimeException ex) {
            throw new AiServiceException(
                    "nutrition-service",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "nutrition-service food catalog is unavailable",
                    ex
            );
        }
    }

    public AiDtos.NutritionPlanRecResponseDto generateNutritionPlan(Map<String, Object> body) {
        return postWithRetry(
                "nutrition-service",
                props.getNutritionUrl() + "/nutrition/plans/generate",
                body,
                AiDtos.NutritionPlanRecResponseDto.class
        );
    }

    public AiDtos.NutritionRecResponseDto recommendNutrition(Map<String, Object> profile,
                                                             String goal,
                                                             String diet,
                                                             int topN,
                                                             List<String> excludedCategories) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (profile != null && !profile.isEmpty()) {
            body.put("profile", profile);
        }
        if (goal != null && !goal.isBlank()) {
            body.put("goal", goal);
        }
        if (diet != null && !diet.isBlank()) {
            body.put("diet", diet);
        }
        body.put("top_n", topN);
        body.put("excluded_categories", excludedCategories != null ? excludedCategories : List.of());

        return postWithRetry("nutrition-service", props.getNutritionUrl() + "/nutrition/recommend", body, AiDtos.NutritionRecResponseDto.class);
    }

    public AiDtos.LifestyleAnalyzeResponseDto analyzeLifestyle(Map<String, Object> payload) {
        return postWithRetry("lifestyle-service", props.getLifestyleUrl() + "/lifestyle/analyze", payload, AiDtos.LifestyleAnalyzeResponseDto.class);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> checkHealth() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("nlp", probeHealth(props.getNlpUrl() + "/health"));
        status.put("exercise", probeHealth(props.getExerciseUrl() + "/health"));
        status.put("nutrition", probeHealth(props.getNutritionUrl() + "/health"));
        status.put("lifestyle", probeHealth(props.getLifestyleUrl() + "/health"));
        return status;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> probeHealth(String url) {
        try {
            Map<String, Object> response = restClient.get().uri(url).retrieve().body(Map.class);
            return response != null ? response : Map.of("status", "unknown");
        } catch (Exception ex) {
            return Map.of("status", "down", "error", ex.getMessage());
        }
    }

    private <T> T postWithRetry(String serviceName, String url, Object body, Class<T> responseType) {
        return executeWithRetry(serviceName, () -> restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(responseType));
    }

    private <T> T executeWithRetry(String serviceName, Supplier<T> action) {
        int attempts = 0;
        int maxAttempts = Math.max(1, props.getMaxRetries() + 1);
        while (true) {
            attempts++;
            try {
                return action.get();
            } catch (HttpClientErrorException ex) {
                HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
                throw new AiServiceException(
                        serviceName,
                        status != null ? status : HttpStatus.BAD_REQUEST,
                        serviceName + " rejected request: " + ex.getResponseBodyAsString(),
                        ex
                );
            } catch (HttpServerErrorException ex) {
                int code = ex.getStatusCode().value();
                boolean retryable = (code == 502 || code == 503 || code == 504);
                if (!retryable || attempts >= maxAttempts) {
                    throw new AiServiceException(
                            serviceName,
                            HttpStatus.BAD_GATEWAY,
                            serviceName + " returned server error (" + code + ")",
                            ex
                    );
                }
            } catch (ResourceAccessException ex) {
                if (attempts >= maxAttempts) {
                    throw new AiServiceException(
                            serviceName,
                            HttpStatus.SERVICE_UNAVAILABLE,
                            serviceName + " is unavailable or timed out",
                            ex
                    );
                }
            }
            sleepBackoff();
        }
    }

    private void sleepBackoff() {
        if (props.getRetryBackoffMs() <= 0) {
            return;
        }
        try {
            Thread.sleep(props.getRetryBackoffMs());
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
