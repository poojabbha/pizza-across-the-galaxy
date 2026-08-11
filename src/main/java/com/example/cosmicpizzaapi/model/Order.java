package com.example.cosmicpizzaapi.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ORDER is a reserved word in SQL, so the table is named "orders".
 */
@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long droneId;

	@Column(nullable = false, precision = 10, scale = 3)
	private BigDecimal weightKg;

	@Column(nullable = false)
	private String customerName;

	public Order(Long droneId, BigDecimal weightKg, String customerName) {
		this.droneId = droneId;
		this.weightKg = weightKg;
		this.customerName = customerName;
	}

}
