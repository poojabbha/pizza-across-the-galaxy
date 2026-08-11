package com.example.cosmicpizzaapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.cosmicpizzaapi.model.Drone;
import com.example.cosmicpizzaapi.repository.DroneRepository;
import com.example.cosmicpizzaapi.repository.OrderRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web-layer coverage for spec 001: status codes, JSON bodies, and whether a row is
 * actually persisted.
 * <p>
 * Deliberately not {@code @Transactional}. Each request commits or rolls back on its own,
 * so AC1's "no Order row is persisted" is verified against a real rollback rather than
 * against an enclosing test transaction. Both tables are cleared and the drone reseeded
 * before every test, so no test depends on data left by another.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private DroneRepository droneRepository;

	@Autowired
	private OrderRepository orderRepository;

	private Long droneId;

	@BeforeEach
	void seedDroneWithFiveKgCapacity() {
		orderRepository.deleteAll();
		droneRepository.deleteAll();
		droneId = droneRepository.save(new Drone("Slice Runner", new BigDecimal("5"))).getId();
	}

	/** AC1 — 422 for an over-capacity order, and no row left behind. */
	@Test
	void overCapacityReturns422() throws Exception {
		mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(orderJson(droneId, "6")))
				.andExpect(status().isUnprocessableEntity());

		assertThat(orderRepository.count()).isZero();
	}

	/** AC2 — 201 at exactly the limit, with the order retrievable by the returned id. */
	@Test
	void atCapacityReturns201() throws Exception {
		String response = mockMvc
				.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(orderJson(droneId, "5")))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();

		JsonNode body = objectMapper.readTree(response);
		assertThat(body.size()).isEqualTo(4);
		assertThat(body.get("droneId").asLong()).isEqualTo(droneId);
		assertThat(body.get("weightKg").decimalValue()).isEqualByComparingTo("5");
		assertThat(body.get("customerName").asText()).isEqualTo("Trillian");

		assertThat(orderRepository.findById(body.get("id").asLong())).isPresent();
	}

	/** AC4 — the rejection body is exactly the three specified fields. */
	@Test
	void rejectionBodyIncludesErrorCodeAndWeights() throws Exception {
		String response = mockMvc
				.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(orderJson(droneId, "6")))
				.andExpect(status().isUnprocessableEntity())
				.andReturn()
				.getResponse()
				.getContentAsString();

		JsonNode body = objectMapper.readTree(response);
		assertThat(body.size()).isEqualTo(3);
		assertThat(body.get("errorCode").asText()).isEqualTo("ORDER_EXCEEDS_DRONE_CAPACITY");
		assertThat(body.get("maxCapacityKg").decimalValue()).isEqualByComparingTo("5");
		assertThat(body.get("submittedWeightKg").decimalValue()).isEqualByComparingTo("6");
	}

	/**
	 * AC5 — an unknown drone is a 404 even when the weight would also breach capacity, so
	 * this fails if the existence check stops short-circuiting the capacity check.
	 */
	@Test
	void unknownDroneReturns404NotCapacityError() throws Exception {
		String response = mockMvc
				.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
						.content(orderJson(droneId + 1000, "6")))
				.andExpect(status().isNotFound())
				.andReturn()
				.getResponse()
				.getContentAsString();

		assertThat(response).doesNotContain("ORDER_EXCEEDS_DRONE_CAPACITY");
		assertThat(orderRepository.count()).isZero();
	}

	private String orderJson(Long droneId, String weightKg) {
		return """
				{"droneId": %d, "weightKg": %s, "customerName": "Trillian"}
				""".formatted(droneId, weightKg);
	}

}
