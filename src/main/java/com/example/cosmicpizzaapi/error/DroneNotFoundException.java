package com.example.cosmicpizzaapi.error;

import lombok.Getter;

@Getter
public class DroneNotFoundException extends RuntimeException {

	private final Long droneId;

	public DroneNotFoundException(Long droneId) {
		super("Drone not found: " + droneId);
		this.droneId = droneId;
	}

}
