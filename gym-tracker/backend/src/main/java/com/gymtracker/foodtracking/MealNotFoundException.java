package com.gymtracker.foodtracking;

public class MealNotFoundException extends RuntimeException {
    public MealNotFoundException(String message) { super(message); }
}
