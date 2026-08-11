package com.example.cosmicpizzaapi.error;

import java.math.BigDecimal;
import lombok.Getter;

@Getter
public class OrderExceedsDroneCapacityException extends RuntimeException {

	private final BigDecimal maxCapacityKg;

	private final BigDecimal submittedWeightKg;

	public OrderExceedsDroneCapacityException(BigDecimal maxCapacityKg, BigDecimal submittedWeightKg) {
		super("Order weight " + submittedWeightKg + "kg exceeds drone capacity " + maxCapacityKg + "kg");
		this.maxCapacityKg = maxCapacityKg;
		this.submittedWeightKg = submittedWeightKg;
	}

}
