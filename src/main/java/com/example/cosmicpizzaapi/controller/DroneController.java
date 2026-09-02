package com.example.cosmicpizzaapi.controller;

import com.example.cosmicpizzaapi.dto.CreateDroneRequest;
import com.example.cosmicpizzaapi.dto.DroneResponse;
import com.example.cosmicpizzaapi.model.Drone;
import com.example.cosmicpizzaapi.service.DroneService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/drones")
@RequiredArgsConstructor
public class DroneController {

	private final DroneService droneService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public DroneResponse createDrone(@Valid @RequestBody CreateDroneRequest request) {
		Drone drone = droneService.createDrone(request.name(), request.maxCapacityKg());
		return DroneResponse.from(drone);
	}

}
