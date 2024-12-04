package com.ibs.ficosota.domino.ficosota_api.exception;

public class ConcurrentRequestException extends RuntimeException {
    public ConcurrentRequestException(String message) {
        super(message);
    }

    public ConcurrentRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
