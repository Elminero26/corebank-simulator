package com.experis.demo.apx.exception;

public class CurrencyMismatchException extends ApxBusinessException {

	public CurrencyMismatchException(String accountNumber, String accountCurrency, String movementCurrency) {
		super(
				"APX_CURRENCY_MISMATCH",
				"La divisa del movimiento (" + movementCurrency + ") no coincide con la divisa de la cuenta "
						+ accountNumber + " (" + accountCurrency + ")"
		);
	}

}
