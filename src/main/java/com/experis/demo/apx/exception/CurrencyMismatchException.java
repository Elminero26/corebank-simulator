package com.experis.demo.apx.exception;

import com.experis.demo.aso.exception.ErrorCode;

public class CurrencyMismatchException extends ApxBusinessException {

	public CurrencyMismatchException(String accountNumber, String accountCurrency, String movementCurrency) {
		super(
				ErrorCode.APX_CURRENCY_MISMATCH,
				"La divisa del movimiento (" + movementCurrency + ") no coincide con la divisa de la cuenta "
						+ accountNumber + " (" + accountCurrency + ")"
		);
	}

}
