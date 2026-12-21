package com.experis.demo.aso.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

	ASO_VALIDATION_ERROR(
			HttpStatus.BAD_REQUEST,
			"La solicitud contiene campos obligatorios ausentes o con formato inválido"
	),
	ASO_MALFORMED_REQUEST(
			HttpStatus.BAD_REQUEST,
			"El cuerpo JSON de la solicitud es inválido o contiene valores con formato/tipo incorrecto"
	),
	ASO_INVALID_PARAMETER(
			HttpStatus.BAD_REQUEST,
			"Uno o más parámetros de la solicitud tienen un formato o valor no permitido"
	),
	ASO_MISSING_PARAMETER(
			HttpStatus.BAD_REQUEST,
			"Falta uno o más parámetros obligatorios en la solicitud"
	),
	ASO_RESOURCE_NOT_FOUND(
			HttpStatus.NOT_FOUND,
			"El recurso o ruta solicitada no existe"
	),
	ASO_MOVEMENT_NOT_FOUND(
			HttpStatus.NOT_FOUND,
			"No se encontró el movimiento solicitado"
	),
	ASO_METHOD_NOT_ALLOWED(
			HttpStatus.METHOD_NOT_ALLOWED,
			"Método HTTP no permitido para este recurso"
	),
	ASO_UNSUPPORTED_MEDIA_TYPE(
			HttpStatus.UNSUPPORTED_MEDIA_TYPE,
			"Tipo de contenido (Content-Type) no soportado"
	),
	ASO_UNAUTHORIZED(
			HttpStatus.UNAUTHORIZED,
			"Autenticación requerida: proporcione un token JWT válido en la cabecera Authorization"
	),
	ASO_INVALID_CREDENTIALS(
			HttpStatus.UNAUTHORIZED,
			"Credenciales inválidas: usuario o contraseña incorrectos"
	),
	ASO_FORBIDDEN(
			HttpStatus.FORBIDDEN,
			"Acceso denegado: no dispone del rol requerido para ejecutar esta operación"
	),
	ASO_INTERNAL_ERROR(
			HttpStatus.INTERNAL_SERVER_ERROR,
			"Error interno al procesar la solicitud en la Capa ASO/APX"
	),
	APX_ACCOUNT_NOT_FOUND(
			HttpStatus.NOT_FOUND,
			"No se encontró la cuenta bancaria solicitada"
	),
	APX_ACCOUNT_INACTIVE(
			HttpStatus.valueOf(422),
			"La cuenta bancaria no se encuentra activa para operar"
	),
	APX_CURRENCY_MISMATCH(
			HttpStatus.valueOf(422),
			"La divisa del movimiento no coincide con la divisa de la cuenta"
	),
	APX_INSUFFICIENT_FUNDS(
			HttpStatus.valueOf(422),
			"Fondos insuficientes para ejecutar el movimiento"
	),
	APX_SAME_ACCOUNT_TRANSFER(
			HttpStatus.valueOf(422),
			"La cuenta origen y la cuenta destino no pueden ser la misma"
	),
	APX_CONCURRENCY_CONFLICT(
			HttpStatus.CONFLICT,
			"Conflicto de concurrencia al actualizar la cuenta; reintente la operación"
	),
	APX_DATA_INTEGRITY_ERROR(
			HttpStatus.CONFLICT,
			"La operación incumple una restricción de integridad de datos"
	),
	LRBA_JOB_EXECUTION_NOT_FOUND(
			HttpStatus.NOT_FOUND,
			"No se encontró la ejecución del Job Batch solicitada"
	),
	LRBA_ERROR_REPORT_NOT_FOUND(
			HttpStatus.NOT_FOUND,
			"No se encontró el archivo error_report.csv para la ejecución solicitada"
	),
	LRBA_INVALID_BATCH_INPUT(
			HttpStatus.BAD_REQUEST,
			"El fichero CSV de entrada para la conciliación no existe o no es legible"
	),
	LRBA_JOB_EXECUTION_ERROR(
			HttpStatus.INTERNAL_SERVER_ERROR,
			"Error al ejecutar el Job de conciliación en la Capa LRBA"
	);

	private final HttpStatus httpStatus;
	private final String defaultMessage;

	ErrorCode(HttpStatus httpStatus, String defaultMessage) {
		this.httpStatus = httpStatus;
		this.defaultMessage = defaultMessage;
	}

	public String code() {
		return name();
	}

	public HttpStatus httpStatus() {
		return httpStatus;
	}

	public String defaultMessage() {
		return defaultMessage;
	}

}
