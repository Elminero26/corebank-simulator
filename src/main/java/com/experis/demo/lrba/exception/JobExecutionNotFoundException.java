package com.experis.demo.lrba.exception;

public class JobExecutionNotFoundException extends RuntimeException {

	public JobExecutionNotFoundException(Long jobExecutionId) {
		super("No se encontró ninguna ejecución del Job de conciliación con ID: " + jobExecutionId);
	}

}
