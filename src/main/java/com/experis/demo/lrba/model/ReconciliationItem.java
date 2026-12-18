package com.experis.demo.lrba.model;

import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.lrba.entity.ReconciliationStatus;
import java.math.BigDecimal;

public record ReconciliationItem(
		ReconciliationCsvRow row,
		ReconciliationStatus preStatus,
		CreateMovementRequest movementRequest,
		BigDecimal parsedAmount,
		String reason
) {

	public static ReconciliationItem readyToApply(ReconciliationCsvRow row, CreateMovementRequest request) {
		return new ReconciliationItem(row, null, request, request.amount(), null);
	}

	public static ReconciliationItem duplicate(ReconciliationCsvRow row, BigDecimal parsedAmount, String reason) {
		return new ReconciliationItem(row, ReconciliationStatus.DUPLICATE, null, parsedAmount, reason);
	}

	public static ReconciliationItem rejected(ReconciliationCsvRow row, BigDecimal parsedAmount, String reason) {
		return new ReconciliationItem(row, ReconciliationStatus.REJECTED, null, parsedAmount, reason);
	}

	public boolean isReadyToApply() {
		return preStatus == null && movementRequest != null;
	}

}
