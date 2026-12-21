package com.experis.demo.apx.exception;

import com.experis.demo.aso.exception.ErrorCode;

public class SameAccountTransferException extends ApxBusinessException {

	public SameAccountTransferException(String accountNumber) {
		super(
				ErrorCode.APX_SAME_ACCOUNT_TRANSFER,
				"No se puede transferir fondos a la misma cuenta bancaria: " + accountNumber
		);
	}

}
