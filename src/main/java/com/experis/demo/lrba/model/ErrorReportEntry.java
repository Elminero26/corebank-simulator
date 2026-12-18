package com.experis.demo.lrba.model;

import java.time.OffsetDateTime;

public record ErrorReportEntry(
		Long jobExecutionId,
		String phase,
		Integer lineNumber,
		String reference,
		String accountNumber,
		String rawInput,
		String errorType,
		String reason,
		OffsetDateTime timestamp
) {
}
