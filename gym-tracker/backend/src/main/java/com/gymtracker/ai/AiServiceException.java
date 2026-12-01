package com.gymtracker.ai;

import org.springframework.http.HttpStatus;

public class AiServiceException extends RuntimeException {
    private final String serviceName;
    private final HttpStatus status;

    public AiServiceException(String serviceName, HttpStatus status, String message) {
        super(message);
        this.serviceName = serviceName;
        this.status = status;
    }

    public AiServiceException(String serviceName, HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.serviceName = serviceName;
        this.status = status;
    }

    public String getServiceName() {
        return serviceName;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
