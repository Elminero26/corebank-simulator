package com.experis.demo.lrba.exception;

public class ErrorReportNotFoundException extends RuntimeException {

	public ErrorReportNotFoundException(Long jobExecutionId) {
		super("No se encontró el informe error_report.csv para la ejecución Batch: " + jobExecutionId);
	}

}
