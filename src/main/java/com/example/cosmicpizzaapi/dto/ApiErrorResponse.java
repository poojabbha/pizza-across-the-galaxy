package com.example.cosmicpizzaapi.dto;

import com.example.cosmicpizzaapi.error.ErrorCode;

/**
 * Error body carrying only a code. Named to avoid confusion with Spring's own
 * org.springframework.web.ErrorResponse.
 */
public record ApiErrorResponse(ErrorCode errorCode) {

}
