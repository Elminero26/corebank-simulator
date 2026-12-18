package com.experis.demo.aso.exception;

public class MovementNotFoundException extends RuntimeException {

	private final String movementId;

	public MovementNotFoundException(String movementId) {
		super("No se encontró el movimiento con identificador: " + movementId);
		this.movementId = movementId;
	}

	public String getMovementId() {
		return movementId;
	}

}
