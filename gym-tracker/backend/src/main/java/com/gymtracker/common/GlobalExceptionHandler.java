package com.gymtracker.common;

import com.gymtracker.ai.AiServiceException;
import com.gymtracker.food.ExternalFoodProviderException;
import com.gymtracker.food.FoodConflictException;
import com.gymtracker.food.FoodNotFoundException;
import com.gymtracker.foodtracking.FoodEntryNotFoundException;
import com.gymtracker.foodtracking.MealLogConflictException;
import com.gymtracker.foodtracking.MealNotFoundException;
import com.gymtracker.foodtracking.NutritionCalculationException;
import com.gymtracker.program.ProgramEditValidationException;
import com.gymtracker.program.ProgramVersionConflictException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(err.getField(), err.getDefaultMessage());
        }
        return buildError(HttpStatus.BAD_REQUEST, "Validation failed", fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "Validation failed", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "Invalid request";
        HttpStatus status = msg.toLowerCase().contains("not found")
                ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;
        return buildError(status, msg, null);
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, Object>> handleSecurityException(SecurityException ex) {
        return buildError(HttpStatus.FORBIDDEN, ex.getMessage(), null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        return buildError(HttpStatus.FORBIDDEN, "Access denied", null);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException ex) {
        return buildError(HttpStatus.UNAUTHORIZED, "Invalid email or password", null);
    }

    @ExceptionHandler(FoodNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleFoodNotFound(FoodNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex.getMessage(), null);
    }

    @ExceptionHandler(FoodConflictException.class)
    public ResponseEntity<Map<String, Object>> handleFoodConflict(FoodConflictException ex) {
        return buildError(HttpStatus.CONFLICT, ex.getMessage(), null);
    }

    @ExceptionHandler(ExternalFoodProviderException.class)
    public ResponseEntity<Map<String, Object>> handleExternalFoodProvider(ExternalFoodProviderException ex) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("provider", ex.getProvider());
        if (ex.getStatus() != null) {
            details.put("providerStatus", ex.getStatus());
        }
        return buildError(HttpStatus.BAD_GATEWAY, ex.getMessage(), details);
    }

    @ExceptionHandler(MealNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleMealNotFound(MealNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex.getMessage(), null);
    }

    @ExceptionHandler(FoodEntryNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleFoodEntryNotFound(FoodEntryNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex.getMessage(), null);
    }

    @ExceptionHandler(NutritionCalculationException.class)
    public ResponseEntity<Map<String, Object>> handleNutritionCalculation(NutritionCalculationException ex) {
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage(), null);
    }

    @ExceptionHandler(MealLogConflictException.class)
    public ResponseEntity<Map<String, Object>> handleMealLogConflict(MealLogConflictException ex) {
        return buildError(HttpStatus.CONFLICT, ex.getMessage(), null);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> handleOptimisticLocking(OptimisticLockingFailureException ex) {
        return buildError(HttpStatus.CONFLICT, "Resource was modified concurrently; retry", null);
    }

    @ExceptionHandler(ProgramVersionConflictException.class)
    public ResponseEntity<Map<String, Object>> handleProgramVersionConflict(ProgramVersionConflictException ex) {
        return buildError(HttpStatus.CONFLICT, ex.getMessage(), null);
    }

    @ExceptionHandler(ProgramEditValidationException.class)
    public ResponseEntity<Map<String, Object>> handleProgramEditValidation(ProgramEditValidationException ex) {
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage(), ex.getErrors());
    }

    @ExceptionHandler(AiServiceException.class)
    public ResponseEntity<Map<String, Object>> handleAiException(AiServiceException ex) {
        return buildError(ex.getStatus(), ex.getMessage(), Map.of("service", ex.getServiceName()));
    }

    private ResponseEntity<Map<String, Object>> buildError(HttpStatus status, String message, Object details) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        if (details != null) {
            body.put("details", details);
        }
        return ResponseEntity.status(status).body(body);
    }
}
