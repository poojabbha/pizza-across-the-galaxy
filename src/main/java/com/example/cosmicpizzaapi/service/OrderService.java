package com.example.cosmicpizzaapi.service;

import com.example.cosmicpizzaapi.error.DroneNotFoundException;
import com.example.cosmicpizzaapi.error.OrderExceedsDroneCapacityException;
import com.example.cosmicpizzaapi.model.Drone;
import com.example.cosmicpizzaapi.model.Order;
import com.example.cosmicpizzaapi.repository.DroneRepository;
import com.example.cosmicpizzaapi.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

	private final DroneRepository droneRepository;

	private final OrderRepository orderRepository;

	/**
	 * Spec 001: the drone lookup runs first and short-circuits, so an unknown drone is
	 * reported as a 404 and never falls through to a 422. The capacity limit is
	 * inclusive, so only a strictly greater weight is rejected. BigDecimal.compareTo is
	 * used rather than equals or a double comparison so that 5 and 5.0 behave alike at
	 * the boundary.
	 */
	@Transactional
	public Order createOrder(Long droneId, BigDecimal weightKg, String customerName) {
		Drone drone = droneRepository.findById(droneId).orElseThrow(() -> new DroneNotFoundException(droneId));

		if (weightKg.compareTo(drone.getMaxCapacityKg()) > 0) {
			throw new OrderExceedsDroneCapacityException(drone.getMaxCapacityKg(), weightKg);
		}

		return orderRepository.save(new Order(droneId, weightKg, customerName));
	}

	/**
	 * Spec 002: the drone's existence is checked explicitly before querying, because
	 * findByDroneId returns an empty list for both a drone with no orders and a drone that
	 * does not exist — so the query alone cannot tell a 200 with [] from a 404.
	 * <p>
	 * The ordering of the returned list is unspecified; no ORDER BY is applied and none may
	 * be assumed by callers or tests.
	 */
	@Transactional(readOnly = true)
	public List<Order> findOrdersForDrone(Long droneId) {
		if (!droneRepository.existsById(droneId)) {
			throw new DroneNotFoundException(droneId);
		}

		return orderRepository.findByDroneId(droneId);
	}

}
