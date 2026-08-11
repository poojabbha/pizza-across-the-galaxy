package com.example.cosmicpizzaapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.cosmicpizzaapi.error.DroneNotFoundException;
import com.example.cosmicpizzaapi.error.OrderExceedsDroneCapacityException;
import com.example.cosmicpizzaapi.model.Drone;
import com.example.cosmicpizzaapi.model.Order;
import com.example.cosmicpizzaapi.repository.DroneRepository;
import com.example.cosmicpizzaapi.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Service-layer coverage for spec 001. Plain JUnit 5 + Mockito, no Spring context — the
 * capacity rule is business logic and is asserted where it lives.
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

	private static final Long DRONE_ID = 1L;

	private static final Long UNKNOWN_DRONE_ID = 9999L;

	@Mock
	private DroneRepository droneRepository;

	@Mock
	private OrderRepository orderRepository;

	@InjectMocks
	private OrderService orderService;

	/** AC1 — 6kg against a 5kg drone is rejected, and nothing is saved. */
	@Test
	void rejectsOrderOverCapacity() {
		when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(droneWithCapacity("5")));

		assertThatExceptionOfType(OrderExceedsDroneCapacityException.class)
				.isThrownBy(() -> orderService.createOrder(DRONE_ID, new BigDecimal("6"), "Ford Prefect"))
				.satisfies(ex -> {
					assertThat(ex.getMaxCapacityKg()).isEqualByComparingTo("5");
					assertThat(ex.getSubmittedWeightKg()).isEqualByComparingTo("6");
				});

		verify(orderRepository, never()).save(any());
	}

	/** AC2 — exactly 5kg on a 5kg drone is accepted, because the limit is inclusive. */
	@Test
	void acceptsOrderAtExactCapacity() {
		when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(droneWithCapacity("5")));
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Order created = orderService.createOrder(DRONE_ID, new BigDecimal("5"), "Trillian");

		assertThat(created.getWeightKg()).isEqualByComparingTo("5");
		assertThat(created.getDroneId()).isEqualTo(DRONE_ID);
		verify(orderRepository).save(any(Order.class));
	}

	/** AC3 — 4kg is strictly under the limit and is accepted the same way as AC2. */
	@Test
	void acceptsOrderUnderCapacity() {
		when(droneRepository.findById(DRONE_ID)).thenReturn(Optional.of(droneWithCapacity("5")));
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Order created = orderService.createOrder(DRONE_ID, new BigDecimal("4"), "Arthur Dent");

		assertThat(created.getWeightKg()).isEqualByComparingTo("4");
		assertThat(created.getCustomerName()).isEqualTo("Arthur Dent");
		verify(orderRepository).save(any(Order.class));
	}

	/**
	 * Spec 002 AC1 — only the requested drone's orders are returned. The never().findAll()
	 * check pins down that the service queries by droneId rather than filtering the whole
	 * table, which is the failure mode a single-drone fixture would hide.
	 */
	@Test
	void returnsOnlyOrdersAssignedToRequestedDrone() {
		when(droneRepository.existsById(DRONE_ID)).thenReturn(true);
		when(orderRepository.findByDroneId(DRONE_ID))
				.thenReturn(List.of(order(DRONE_ID, "1", "Zaphod"), order(DRONE_ID, "2", "Trillian"),
						order(DRONE_ID, "3", "Marvin")));

		List<Order> orders = orderService.findOrdersForDrone(DRONE_ID);

		assertThat(orders).hasSize(3).allSatisfy(order -> assertThat(order.getDroneId()).isEqualTo(DRONE_ID));
		verify(orderRepository, never()).findAll();
	}

	/**
	 * Spec 002 AC3 — an unknown drone throws before the order query runs, so the caller can
	 * never receive an empty list that would be indistinguishable from a drone with no
	 * orders.
	 */
	@Test
	void unknownDroneThrowsDroneNotFound() {
		when(droneRepository.existsById(UNKNOWN_DRONE_ID)).thenReturn(false);

		assertThatExceptionOfType(DroneNotFoundException.class)
				.isThrownBy(() -> orderService.findOrdersForDrone(UNKNOWN_DRONE_ID));

		verify(orderRepository, never()).findByDroneId(any());
	}

	private Drone droneWithCapacity(String maxCapacityKg) {
		Drone drone = new Drone("Slice Runner", new BigDecimal(maxCapacityKg));
		drone.setId(DRONE_ID);
		return drone;
	}

	private Order order(Long droneId, String weightKg, String customerName) {
		return new Order(droneId, new BigDecimal(weightKg), customerName);
	}

}
