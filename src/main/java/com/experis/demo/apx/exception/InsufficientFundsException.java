package com.experis.demo.apx.exception;

import com.experis.demo.aso.exception.ErrorCode;
import java.math.BigDecimal;

public class InsufficientFundsException extends ApxBusinessException {

	public InsufficientFundsException(
			String accountNumber,
			BigDecimal availableBalance,
			BigDecimal requestedAmount,
			String currency
	) {
		super(
				ErrorCode.APX_INSUFFICIENT_FUNDS,
				"Fondos insuficientes en la cuenta " + accountNumber
						+ ": saldo disponible " + availableBalance + " " + currency
						+ ", importe solicitado " + requestedAmount + " " + currency
		);
	}

}
