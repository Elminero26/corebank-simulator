package com.experis.demo.apx.exception;

public abstract class ApxBusinessException extends RuntimeException {

	private final String errorCode;

	protected ApxBusinessException(String errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

	public String getErrorCode() {
		return errorCode;
	}

}
