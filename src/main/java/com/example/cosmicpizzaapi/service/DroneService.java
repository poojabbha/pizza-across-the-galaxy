package com.example.cosmicpizzaapi.service;

import com.example.cosmicpizzaapi.model.Drone;
import com.example.cosmicpizzaapi.repository.DroneRepository;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DroneService {

	private final DroneRepository droneRepository;

	@Transactional
	public Drone createDrone(String name, BigDecimal maxCapacityKg) {
		return droneRepository.save(new Drone(name, maxCapacityKg));
	}

}
