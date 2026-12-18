package com.experis.demo.lrba.exception;

import com.experis.demo.lrba.model.ReconciliationCsvRow;

public class CorruptRecordException extends RuntimeException {

	private final ReconciliationCsvRow row;

	public CorruptRecordException(ReconciliationCsvRow row, String message) {
		super(message);
		this.row = row;
	}

	public ReconciliationCsvRow getRow() {
		return row;
	}

}
