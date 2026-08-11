package com.example.cosmicpizzaapi.controller;

import com.example.cosmicpizzaapi.dto.OrderResponse;
import com.example.cosmicpizzaapi.service.OrderService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Spec 002. Separate from OrderController because this path is rooted at /api/drones.
 * A 404 for an unknown drone is produced by DroneNotFoundException and mapped by
 * GlobalExceptionHandler, so there is no error handling here.
 */
@RestController
@RequestMapping("/api/drones")
@RequiredArgsConstructor
public class DroneOrderController {

	private final OrderService orderService;

	@GetMapping("/{droneId}/orders")
	public List<OrderResponse> listOrdersForDrone(@PathVariable Long droneId) {
		return orderService.findOrdersForDrone(droneId).stream().map(OrderResponse::from).toList();
	}

}
