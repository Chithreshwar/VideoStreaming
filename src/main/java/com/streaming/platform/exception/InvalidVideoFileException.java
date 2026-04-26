package com.streaming.platform.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidVideoFileException extends RuntimeException {
    public InvalidVideoFileException(String message) {
        super(message);
    }
}

