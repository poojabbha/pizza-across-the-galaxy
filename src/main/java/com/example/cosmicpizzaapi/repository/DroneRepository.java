package com.example.cosmicpizzaapi.repository;

import com.example.cosmicpizzaapi.model.Drone;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DroneRepository extends JpaRepository<Drone, Long> {

}
