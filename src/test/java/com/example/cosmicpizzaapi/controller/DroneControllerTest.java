package com.example.cosmicpizzaapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.cosmicpizzaapi.repository.DroneRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web-layer coverage for spec 003: status codes, JSON bodies, and whether a row is
 * actually persisted. Not {@code @Transactional}, following the pattern established by
 * {@code OrderControllerTest} — drones are cleared before every test.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DroneControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private DroneRepository droneRepository;

	@BeforeEach
	void clearDrones() {
		droneRepository.deleteAll();
	}

	/** AC1 — a valid request is created, persisted, and retrievable by the returned id. */
	@Test
	void createsDroneReturns201() throws Exception {
		String response = mockMvc.perform(post("/api/drones").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name": "Slice Runner", "maxCapacityKg": 5}
						""")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

		JsonNode body = objectMapper.readTree(response);
		assertThat(body.get("name").asText()).isEqualTo("Slice Runner");
		assertThat(body.get("maxCapacityKg").decimalValue()).isEqualByComparingTo("5");
		assertThat(droneRepository.findById(body.get("id").asLong())).isPresent();
	}

	/** AC2 — a blank name is rejected before persistence. */
	@Test
	void blankNameReturns400() throws Exception {
		mockMvc.perform(post("/api/drones").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "", "maxCapacityKg": 5}
				""")).andExpect(status().isBadRequest());

		assertThat(droneRepository.count()).isZero();
	}

	/** AC3 — a non-positive capacity is rejected before persistence. */
	@Test
	void nonPositiveCapacityReturns400() throws Exception {
		mockMvc.perform(post("/api/drones").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Slice Runner", "maxCapacityKg": 0}
				""")).andExpect(status().isBadRequest());

		assertThat(droneRepository.count()).isZero();
	}

	/** AC4 — a client-supplied id is ignored; the server generates its own. */
	@Test
	void clientSuppliedIdIsIgnored() throws Exception {
		String response = mockMvc.perform(post("/api/drones").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"id": 999999, "name": "Slice Runner", "maxCapacityKg": 5}
						""")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

		JsonNode body = objectMapper.readTree(response);
		assertThat(body.get("id").asLong()).isNotEqualTo(999999L);
	}

}
