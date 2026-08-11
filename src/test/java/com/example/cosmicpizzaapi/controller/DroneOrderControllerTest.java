package com.example.cosmicpizzaapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.cosmicpizzaapi.model.Drone;
import com.example.cosmicpizzaapi.model.Order;
import com.example.cosmicpizzaapi.repository.DroneRepository;
import com.example.cosmicpizzaapi.repository.OrderRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web-layer coverage for spec 002.
 * <p>
 * Follows the same pattern as OrderControllerTest: not {@code @Transactional}, both tables
 * cleared and reseeded before each test, so assertions run against committed state.
 * <p>
 * The fixture deliberately gives a <em>second</em> drone its own orders. An implementation
 * that returns every order in the table passes a single-drone fixture, so AC1 is only
 * meaningful with more than one drone populated.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DroneOrderControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private DroneRepository droneRepository;

	@Autowired
	private OrderRepository orderRepository;

	private Long droneWithOrdersId;

	private Long otherDroneId;

	private Long emptyDroneId;

	private List<Long> expectedOrderIds;

	@BeforeEach
	void seedTwoLoadedDronesAndOneIdleDrone() {
		orderRepository.deleteAll();
		droneRepository.deleteAll();

		droneWithOrdersId = droneRepository.save(new Drone("Slice Runner", new BigDecimal("5"))).getId();
		otherDroneId = droneRepository.save(new Drone("Crust Cruiser", new BigDecimal("5"))).getId();
		emptyDroneId = droneRepository.save(new Drone("Idle Orbiter", new BigDecimal("5"))).getId();

		expectedOrderIds = List.of(saveOrder(droneWithOrdersId, "1", "Zaphod"),
				saveOrder(droneWithOrdersId, "2.5", "Trillian"), saveOrder(droneWithOrdersId, "3", "Marvin"));

		saveOrder(otherDroneId, "4", "Ford Prefect");
		saveOrder(otherDroneId, "5", "Arthur Dent");
	}

	/** AC1 — all three of the drone's orders, and none belonging to the other drone. */
	@Test
	void returnsAllOrdersForDrone() throws Exception {
		JsonNode body = getOrders(droneWithOrdersId);

		assertThat(body.isArray()).isTrue();
		assertThat(idsOf(body)).containsExactlyInAnyOrderElementsOf(expectedOrderIds);
		body.forEach(order -> assertThat(order.get("droneId").asLong()).isEqualTo(droneWithOrdersId));
	}

	/** AC2 — a drone that exists with no orders is 200 and an empty array, not a 404. */
	@Test
	void droneWithNoOrdersReturnsEmptyList() throws Exception {
		String raw = mockMvc.perform(get("/api/drones/{droneId}/orders", emptyDroneId))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertThat(raw.trim()).isEqualTo("[]");
	}

	/** AC3 — an unknown drone is 404 with the shared error code, not 200 with an empty array. */
	@Test
	void unknownDroneReturns404() throws Exception {
		String raw = mockMvc.perform(get("/api/drones/{droneId}/orders", emptyDroneId + 1000))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();

		JsonNode body = objectMapper.readTree(raw);
		assertThat(body.size()).isEqualTo(1);
		assertThat(body.get("errorCode").asText()).isEqualTo("DRONE_NOT_FOUND");
	}

	/** AC4 — every element carries the frozen OrderResponse fields, weight compared numerically. */
	@Test
	void returnedOrdersIncludeWeightAndCustomerName() throws Exception {
		JsonNode body = getOrders(droneWithOrdersId);

		Map<String, BigDecimal> weightByCustomer = new HashMap<>();
		body.forEach(order -> {
			assertThat(order.size()).isEqualTo(4);
			assertThat(order.hasNonNull("id")).isTrue();
			assertThat(order.get("droneId").asLong()).isEqualTo(droneWithOrdersId);
			weightByCustomer.put(order.get("customerName").asText(), order.get("weightKg").decimalValue());
		});

		assertThat(weightByCustomer).hasSize(3);
		assertThat(weightByCustomer.get("Zaphod")).isEqualByComparingTo("1");
		assertThat(weightByCustomer.get("Trillian")).isEqualByComparingTo("2.5");
		assertThat(weightByCustomer.get("Marvin")).isEqualByComparingTo("3");
	}

	private JsonNode getOrders(Long droneId) throws Exception {
		String raw = mockMvc.perform(get("/api/drones/{droneId}/orders", droneId))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(raw);
	}

	private List<Long> idsOf(JsonNode array) {
		List<Long> ids = new ArrayList<>();
		array.forEach(node -> ids.add(node.get("id").asLong()));
		return ids;
	}

	private Long saveOrder(Long droneId, String weightKg, String customerName) {
		return orderRepository.save(new Order(droneId, new BigDecimal(weightKg), customerName)).getId();
	}

}
