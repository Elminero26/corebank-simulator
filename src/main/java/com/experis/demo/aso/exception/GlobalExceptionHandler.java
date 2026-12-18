package com.experis.demo.aso.exception;

import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.exception.ApxBusinessException;
import com.experis.demo.aso.dto.ErrorResponse;
import com.experis.demo.aso.dto.FieldErrorDetail;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidationException(
			MethodArgumentNotValidException ex,
			HttpServletRequest request
	) {
		List<FieldErrorDetail> fieldErrors = ex.getBindingResult()
				.getFieldErrors()
				.stream()
				.sorted(Comparator.comparing(FieldError::getField))
				.map(error -> new FieldErrorDetail(
						error.getField(),
						error.getDefaultMessage(),
						error.getRejectedValue()))
				.toList();

		ErrorResponse body = new ErrorResponse(
				"ASO_VALIDATION_ERROR",
				"La solicitud contiene campos obligatorios ausentes o con formato inválido",
				HttpStatus.BAD_REQUEST.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				fieldErrors
		);
		return ResponseEntity.badRequest().body(body);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ErrorResponse> handleHandlerMethodValidationException(
			HandlerMethodValidationException ex,
			HttpServletRequest request
	) {
		List<FieldErrorDetail> fieldErrors = ex.getParameterValidationResults()
				.stream()
				.flatMap(result -> result.getResolvableErrors().stream()
						.map(err -> new FieldErrorDetail(
								result.getMethodParameter().getParameterName(),
								err.getDefaultMessage(),
								result.getArgument())))
				.toList();

		ErrorResponse body = new ErrorResponse(
				"ASO_VALIDATION_ERROR",
				"Parámetros de entrada inválidos",
				HttpStatus.BAD_REQUEST.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				fieldErrors
		);
		return ResponseEntity.badRequest().body(body);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleConstraintViolationException(
			ConstraintViolationException ex,
			HttpServletRequest request
	) {
		List<FieldErrorDetail> fieldErrors = ex.getConstraintViolations()
				.stream()
				.map(violation -> new FieldErrorDetail(
						extractParameterName(violation.getPropertyPath().toString()),
						violation.getMessage(),
						violation.getInvalidValue()))
				.toList();

		ErrorResponse body = new ErrorResponse(
				"ASO_VALIDATION_ERROR",
				"Violación de restricciones en los parámetros de entrada",
				HttpStatus.BAD_REQUEST.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				fieldErrors
		);
		return ResponseEntity.badRequest().body(body);
	}

	private String extractParameterName(String propertyPath) {
		int lastDot = propertyPath.lastIndexOf('.');
		return lastDot >= 0 ? propertyPath.substring(lastDot + 1) : propertyPath;
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleMessageNotReadable(
			HttpMessageNotReadableException ex,
			HttpServletRequest request
	) {
		ErrorResponse body = new ErrorResponse(
				"ASO_MALFORMED_REQUEST",
				"El cuerpo JSON de la solicitud es inválido o contiene valores con formato/tipo incorrecto",
				HttpStatus.BAD_REQUEST.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				List.of()
		);
		return ResponseEntity.badRequest().body(body);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponse> handleTypeMismatch(
			MethodArgumentTypeMismatchException ex,
			HttpServletRequest request
	) {
		FieldErrorDetail detail = new FieldErrorDetail(
				ex.getName(),
				"Valor inválido para el parámetro '" + ex.getName() + "'",
				ex.getValue()
		);
		ErrorResponse body = new ErrorResponse(
				"ASO_INVALID_PARAMETER",
				"Uno o más parámetros de la consulta tienen un formato o valor no permitido",
				HttpStatus.BAD_REQUEST.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				List.of(detail)
		);
		return ResponseEntity.badRequest().body(body);
	}

	@ExceptionHandler(MovementNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(
			MovementNotFoundException ex,
			HttpServletRequest request
	) {
		ErrorResponse body = new ErrorResponse(
				"ASO_MOVEMENT_NOT_FOUND",
				ex.getMessage(),
				HttpStatus.NOT_FOUND.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				List.of()
		);
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
	}

	@ExceptionHandler(AccountNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleAccountNotFound(
			AccountNotFoundException ex,
			HttpServletRequest request
	) {
		ErrorResponse body = new ErrorResponse(
				"APX_ACCOUNT_NOT_FOUND",
				ex.getMessage(),
				HttpStatus.NOT_FOUND.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				List.of()
		);
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
	}

	@ExceptionHandler(ApxBusinessException.class)
	public ResponseEntity<ErrorResponse> handleApxBusinessException(
			ApxBusinessException ex,
			HttpServletRequest request
	) {
		HttpStatus status = HttpStatus.valueOf(422);
		ErrorResponse body = new ErrorResponse(
				ex.getErrorCode(),
				ex.getMessage(),
				status.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				List.of()
		);
		return ResponseEntity.status(status).body(body);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleGenericException(
			Exception ex,
			HttpServletRequest request
	) {
		ErrorResponse body = new ErrorResponse(
				"ASO_INTERNAL_ERROR",
				"Error interno al procesar la solicitud en la Capa ASO",
				HttpStatus.INTERNAL_SERVER_ERROR.value(),
				OffsetDateTime.now(ZoneOffset.UTC),
				request.getRequestURI(),
				List.of()
		);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
	}

}
