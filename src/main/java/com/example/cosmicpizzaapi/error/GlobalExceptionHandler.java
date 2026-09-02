package com.example.cosmicpizzaapi.error;

import com.example.cosmicpizzaapi.dto.ApiErrorResponse;
import com.example.cosmicpizzaapi.dto.CapacityExceededResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Centralises HTTP mapping so controllers never build error bodies themselves.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(DroneNotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ApiErrorResponse handleDroneNotFound(DroneNotFoundException ex) {
		return new ApiErrorResponse(ErrorCode.DRONE_NOT_FOUND);
	}

	@ExceptionHandler(OrderExceedsDroneCapacityException.class)
	@ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
	public CapacityExceededResponse handleOrderExceedsDroneCapacity(OrderExceedsDroneCapacityException ex) {
		return new CapacityExceededResponse(ErrorCode.ORDER_EXCEEDS_DRONE_CAPACITY, ex.getMaxCapacityKg(),
				ex.getSubmittedWeightKg());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ApiErrorResponse handleInvalidRequest(MethodArgumentNotValidException ex) {
		return new ApiErrorResponse(ErrorCode.INVALID_DRONE_REQUEST);
	}

}
