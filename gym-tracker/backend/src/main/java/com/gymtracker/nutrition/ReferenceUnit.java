package com.gymtracker.nutrition;

public enum ReferenceUnit {
    G("g"),
    ML("ml");

    private final String dbValue;

    ReferenceUnit(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static ReferenceUnit parse(String value) {
        if (value == null || value.isBlank()) {
            return G;
        }
        String normalized = value.trim().toLowerCase();
        if (normalized.equals("ml") || normalized.equals("l")) {
            return ML;
        }
        return G;
    }
}
