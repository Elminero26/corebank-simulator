package com.experis.demo.apx.exception;

public class InvalidTransactionFilterException extends RuntimeException {

	private final String field;
	private final Object rejectedValue;

	public InvalidTransactionFilterException(String field, Object rejectedValue, String message) {
		super(message);
		this.field = field;
		this.rejectedValue = rejectedValue;
	}

	public String getField() {
		return field;
	}

	public Object getRejectedValue() {
		return rejectedValue;
	}

}
