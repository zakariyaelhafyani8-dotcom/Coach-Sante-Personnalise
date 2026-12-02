package com.gymtracker.foodtracking;

public class FoodEntryNotFoundException extends RuntimeException {
    public FoodEntryNotFoundException(String message) { super(message); }
}
