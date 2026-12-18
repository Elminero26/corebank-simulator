package com.experis.demo.apx.exception;

import com.experis.demo.aso.exception.ErrorCode;

public abstract class ApxBusinessException extends RuntimeException {

	private final ErrorCode errorCode;

	protected ApxBusinessException(ErrorCode errorCode, String message) {
		super(message);
		this.errorCode = errorCode;
	}

	public ErrorCode getErrorCode() {
		return errorCode;
	}

}
