package com.example.cosmicpizzaapi.dto;

import com.example.cosmicpizzaapi.error.ErrorCode;
import java.math.BigDecimal;

/**
 * The 422 body required by spec 001 AC4 — exactly these three fields, in this order.
 */
public record CapacityExceededResponse(ErrorCode errorCode, BigDecimal maxCapacityKg, BigDecimal submittedWeightKg) {

}
