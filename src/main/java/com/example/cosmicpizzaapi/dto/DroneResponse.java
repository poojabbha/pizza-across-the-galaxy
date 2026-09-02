package com.example.cosmicpizzaapi.dto;

import com.example.cosmicpizzaapi.model.Drone;
import java.math.BigDecimal;

public record DroneResponse(Long id, String name, BigDecimal maxCapacityKg) {

	public static DroneResponse from(Drone drone) {
		return new DroneResponse(drone.getId(), drone.getName(), drone.getMaxCapacityKg());
	}

}
