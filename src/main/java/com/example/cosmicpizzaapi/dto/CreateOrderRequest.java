package com.example.cosmicpizzaapi.dto;

import java.math.BigDecimal;

/**
 * Spec 001 puts validation of weightKg beyond the capacity rule out of scope, so this
 * carries no Bean Validation constraints.
 */
public record CreateOrderRequest(Long droneId, BigDecimal weightKg, String customerName) {

}
