package com.experis.demo.lrba.model;

public record ReconciliationCsvRow(
		String reference,
		String accountNumber,
		String movementType,
		String amount,
		String currency,
		String operationDate,
		String valueDate,
		String concept,
		String channel
) {
}
