package com.example.cosmicpizzaapi.repository;

import com.example.cosmicpizzaapi.model.Order;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

	/**
	 * Spec 002: derived query, no JPQL. Returns an empty list both for a drone with no
	 * orders and for a drone that does not exist, which is why the caller must check drone
	 * existence separately.
	 */
	List<Order> findByDroneId(Long droneId);

}
