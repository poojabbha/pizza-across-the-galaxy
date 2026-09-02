package com.example.cosmicpizzaapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.cosmicpizzaapi.model.Drone;
import com.example.cosmicpizzaapi.repository.DroneRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Service-layer coverage for spec 003. Plain JUnit 5 + Mockito, no Spring context.
 */
@ExtendWith(MockitoExtension.class)
class DroneServiceTest {

	@Mock
	private DroneRepository droneRepository;

	@InjectMocks
	private DroneService droneService;

	/** AC1 — the drone is built from the given name/capacity and persisted. */
	@Test
	void createsAndPersistsDrone() {
		when(droneRepository.save(any(Drone.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Drone created = droneService.createDrone("Slice Runner", new BigDecimal("5"));

		assertThat(created.getName()).isEqualTo("Slice Runner");
		assertThat(created.getMaxCapacityKg()).isEqualByComparingTo("5");
		verify(droneRepository).save(any(Drone.class));
	}

}
