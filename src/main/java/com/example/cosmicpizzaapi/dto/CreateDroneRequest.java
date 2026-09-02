package com.example.cosmicpizzaapi.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Ignores unknown properties so a client-supplied "id" is dropped rather than rejected
 * (spec 003 AC4) — there is no id field here for it to bind to regardless.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateDroneRequest(@NotBlank String name,
		@NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal maxCapacityKg) {

}
