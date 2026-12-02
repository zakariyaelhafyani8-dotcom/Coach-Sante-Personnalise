package com.gymtracker.food;

public class ExternalFoodProviderException extends RuntimeException {

    private final String provider;
    private final Integer status;

    public ExternalFoodProviderException(String provider, String message) {
        this(provider, null, message, null);
    }

    public ExternalFoodProviderException(String provider, String message, Throwable cause) {
        this(provider, null, message, cause);
    }

    public ExternalFoodProviderException(String provider, Integer status, String message) {
        this(provider, status, message, null);
    }

    public ExternalFoodProviderException(String provider, Integer status, String message, Throwable cause) {
        super(message, cause);
        this.provider = provider;
        this.status = status;
    }

    public String getProvider() { return provider; }
    public Integer getStatus() { return status; }
}
