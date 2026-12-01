package com.mpconverte.common;

import org.springframework.http.HttpStatus;

/** Erro de negocio com status HTTP e mensagem que podem ser mostrados ao usuario. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
