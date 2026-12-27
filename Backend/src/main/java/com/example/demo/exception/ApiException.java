package com.example.demo.exception;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public ApiException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ApiException notFound(String resourceName) {
        return new ApiException(HttpStatus.NOT_FOUND, resourceName + " not found");
    }

    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    public static ApiException serverError(String message, Throwable cause) {
        return new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, message, cause);
    }

    public static ApiException emailExists() {
        return conflict("An account with this email already exists");
    }

    public static ApiException insufficientStock() {
        return conflict("There is not enough available stock to fulfill the requested quantity");
    }

    public static ApiException productUnavailable() {
        return conflict("Product is not currently available for purchase");
    }

    public static ApiException imageStorageFailed() {
        return new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "The product image could not be stored");
    }

    public static ApiException imageStorageFailed(Throwable cause) {
        return serverError("The product image could not be stored", cause);
    }
}
