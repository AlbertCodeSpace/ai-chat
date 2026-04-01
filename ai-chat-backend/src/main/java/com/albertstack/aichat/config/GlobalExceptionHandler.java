package com.albertstack.aichat.config;

import com.albertstack.aichat.common.ApiResponse;
import com.albertstack.aichat.common.ResultCode;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import reactor.core.publisher.Mono;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Mono<ApiResponse<Void>> handleRuntimeException(RuntimeException e) {
        return Mono.just(ApiResponse.error(ResultCode.BAD_REQUEST, e.getMessage()));
    }

}