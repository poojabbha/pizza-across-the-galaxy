package com.example.cosmicpizzaapi.dto;

import com.example.cosmicpizzaapi.model.Order;
import java.math.BigDecimal;

/**
 * The frozen success shape from spec 001's Baseline section. Do not reorder or rename.
 */
public record OrderResponse(Long id, Long droneId, BigDecimal weightKg, String customerName) {

	public static OrderResponse from(Order order) {
		return new OrderResponse(order.getId(), order.getDroneId(), order.getWeightKg(), order.getCustomerName());
	}

}
