package com.gymtracker.model;

public enum Equipment {
    BARBELL("Barbell"),
    DUMBBELL("Dumbbell"),
    CABLE("Cable"),
    MACHINE("Machine"),
    BODYWEIGHT("Bodyweight"),
    SMITH_MACHINE("Smith Machine"),
    KETTLEBELL("Kettlebell"),
    OTHER("Other");

    private final String displayName;

    Equipment(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
