package com.experis.demo.aso.exception;

import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.exception.ApxBusinessException;
import com.experis.demo.apx.exception.InvalidTransactionFilterException;
import com.experis.demo.aso.dto.ErrorResponse;
import com.experis.demo.aso.dto.FieldErrorDetail;
import com.experis.demo.lrba.exception.BatchExecutionException;
import com.experis.demo.lrba.exception.ErrorReportNotFoundException;
import com.experis.demo.lrba.exception.InvalidBatchInputException;
import com.experis.demo.lrba.exception.JobExecutionNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.databind.exc.InvalidFormatException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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

		return buildError(ErrorCode.ASO_VALIDATION_ERROR, null, request, fieldErrors, ex);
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
				.sorted(Comparator.comparing(FieldErrorDetail::field, Comparator.nullsLast(String::compareTo)))
				.toList();

		return buildError(ErrorCode.ASO_VALIDATION_ERROR, "Parámetros de entrada inválidos", request, fieldErrors, ex);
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
				.sorted(Comparator.comparing(FieldErrorDetail::field))
				.toList();

		return buildError(
				ErrorCode.ASO_VALIDATION_ERROR,
				"Violación de restricciones en los parámetros de entrada",
				request,
				fieldErrors,
				ex
		);
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ErrorResponse> handleMissingParameter(
			MissingServletRequestParameterException ex,
			HttpServletRequest request
	) {
		FieldErrorDetail detail = new FieldErrorDetail(
				ex.getParameterName(),
				"El parámetro obligatorio '" + ex.getParameterName() + "' no fue enviado",
				null
		);
		return buildError(ErrorCode.ASO_MISSING_PARAMETER, null, request, List.of(detail), ex);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleMessageNotReadable(
			HttpMessageNotReadableException ex,
			HttpServletRequest request
	) {
		InvalidFormatException invalidFormat = findCause(ex, InvalidFormatException.class);
		if (invalidFormat != null) {
			String fieldName = invalidFormat.getPath().stream()
					.map(ref -> ref.getPropertyName() != null ? ref.getPropertyName() : "[" + ref.getIndex() + "]")
					.collect(Collectors.joining("."));
			String detailMessage = buildTypeFormatMessage(fieldName, invalidFormat.getTargetType());
			FieldErrorDetail detail = new FieldErrorDetail(
					fieldName.isBlank() ? "body" : fieldName,
					detailMessage,
					invalidFormat.getValue()
			);
			return buildError(ErrorCode.ASO_MALFORMED_REQUEST, detailMessage, request, List.of(detail), ex);
		}
		return buildError(ErrorCode.ASO_MALFORMED_REQUEST, null, request, List.of(), ex);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponse> handleTypeMismatch(
			MethodArgumentTypeMismatchException ex,
			HttpServletRequest request
	) {
		String detailMessage = buildTypeFormatMessage(ex.getName(), ex.getRequiredType());
		FieldErrorDetail detail = new FieldErrorDetail(ex.getName(), detailMessage, ex.getValue());
		return buildError(ErrorCode.ASO_INVALID_PARAMETER, null, request, List.of(detail), ex);
	}

	@ExceptionHandler(InvalidTransactionFilterException.class)
	public ResponseEntity<ErrorResponse> handleInvalidTransactionFilter(
			InvalidTransactionFilterException ex,
			HttpServletRequest request
	) {
		FieldErrorDetail detail = new FieldErrorDetail(ex.getField(), ex.getMessage(), ex.getRejectedValue());
		return buildError(ErrorCode.ASO_INVALID_PARAMETER, ex.getMessage(), request, List.of(detail), ex);
	}

	@ExceptionHandler(MovementNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleMovementNotFound(
			MovementNotFoundException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.ASO_MOVEMENT_NOT_FOUND, ex.getMessage(), request, List.of(), ex);
	}

	@ExceptionHandler(AccountNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleAccountNotFound(
			AccountNotFoundException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.APX_ACCOUNT_NOT_FOUND, ex.getMessage(), request, List.of(), ex);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ErrorResponse> handleNoResourceFound(
			NoResourceFoundException ex,
			HttpServletRequest request
	) {
		String message = "El recurso solicitado '" + request.getRequestURI() + "' no existe";
		return buildError(ErrorCode.ASO_RESOURCE_NOT_FOUND, message, request, List.of(), ex);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotSupported(
			HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request
	) {
		String supported = ex.getSupportedHttpMethods() != null && !ex.getSupportedHttpMethods().isEmpty()
				? ex.getSupportedHttpMethods().stream().map(Object::toString).collect(Collectors.joining(", "))
				: "ninguno";
		String message = "El método HTTP '" + ex.getMethod() + "' no está permitido en esta ruta. Métodos soportados: "
				+ supported;
		return buildError(ErrorCode.ASO_METHOD_NOT_ALLOWED, message, request, List.of(), ex);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(
			HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request
	) {
		String message = "Content-Type '" + ex.getContentType() + "' no soportado. Utilice 'application/json'";
		return buildError(ErrorCode.ASO_UNSUPPORTED_MEDIA_TYPE, message, request, List.of(), ex);
	}

	@ExceptionHandler(ApxBusinessException.class)
	public ResponseEntity<ErrorResponse> handleApxBusinessException(
			ApxBusinessException ex,
			HttpServletRequest request
	) {
		return buildError(ex.getErrorCode(), ex.getMessage(), request, List.of(), ex);
	}

	@ExceptionHandler({ OptimisticLockingFailureException.class, PessimisticLockingFailureException.class })
	public ResponseEntity<ErrorResponse> handleConcurrencyConflict(
			Exception ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.APX_CONCURRENCY_CONFLICT, null, request, List.of(), ex);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(
			DataIntegrityViolationException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.APX_DATA_INTEGRITY_ERROR, null, request, List.of(), ex);
	}

	@ExceptionHandler(JobExecutionNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleJobExecutionNotFound(
			JobExecutionNotFoundException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.LRBA_JOB_EXECUTION_NOT_FOUND, ex.getMessage(), request, List.of(), ex);
	}

	@ExceptionHandler(ErrorReportNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleErrorReportNotFound(
			ErrorReportNotFoundException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.LRBA_ERROR_REPORT_NOT_FOUND, ex.getMessage(), request, List.of(), ex);
	}

	@ExceptionHandler(InvalidBatchInputException.class)
	public ResponseEntity<ErrorResponse> handleInvalidBatchInput(
			InvalidBatchInputException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.LRBA_INVALID_BATCH_INPUT, ex.getMessage(), request, List.of(), ex);
	}

	@ExceptionHandler(BatchExecutionException.class)
	public ResponseEntity<ErrorResponse> handleBatchExecutionError(
			BatchExecutionException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.LRBA_JOB_EXECUTION_ERROR, null, request, List.of(), ex);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ErrorResponse> handleAuthenticationException(
			AuthenticationException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.ASO_INVALID_CREDENTIALS, null, request, List.of(), ex);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ErrorResponse> handleAccessDeniedException(
			AccessDeniedException ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.ASO_FORBIDDEN, null, request, List.of(), ex);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleGenericException(
			Exception ex,
			HttpServletRequest request
	) {
		return buildError(ErrorCode.ASO_INTERNAL_ERROR, null, request, List.of(), ex);
	}

	private ResponseEntity<ErrorResponse> buildError(
			ErrorCode errorCode,
			String customMessage,
			HttpServletRequest request,
			List<FieldErrorDetail> fieldErrors,
			Exception ex
	) {
		HttpStatus status = errorCode.httpStatus();
		String message = (customMessage != null && !customMessage.isBlank())
				? customMessage
				: errorCode.defaultMessage();
		String traceId = resolveTraceId(request);
		String path = request.getRequestURI();

		if (status.is5xxServerError()) {
			log.error("traceId={} status={} code={} path={} message={}",
					traceId, status.value(), errorCode.code(), path, message, ex);
		}
		else {
			log.warn("traceId={} status={} code={} path={} message={}",
					traceId, status.value(), errorCode.code(), path, message);
		}

		ErrorResponse body = new ErrorResponse(
				errorCode.code(),
				message,
				status.value(),
				status.getReasonPhrase(),
				OffsetDateTime.now(ZoneOffset.UTC),
				path,
				traceId,
				fieldErrors
		);

		return ResponseEntity.status(status)
				.header(CORRELATION_ID_HEADER, traceId)
				.body(body);
	}

	private String resolveTraceId(HttpServletRequest request) {
		String headerValue = request.getHeader(CORRELATION_ID_HEADER);
		if (headerValue != null && !headerValue.isBlank()) {
			return headerValue.trim();
		}
		return "trc-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
	}

	private String extractParameterName(String propertyPath) {
		int lastDot = propertyPath.lastIndexOf('.');
		return lastDot >= 0 ? propertyPath.substring(lastDot + 1) : propertyPath;
	}

	private String buildTypeFormatMessage(String fieldName, Class<?> targetType) {
		String target = (fieldName != null && !fieldName.isBlank()) ? "'" + fieldName + "'" : "el campo";
		if (targetType != null && targetType.isEnum()) {
			String allowedValues = Arrays.stream(targetType.getEnumConstants())
					.map(Object::toString)
					.collect(Collectors.joining(", "));
			return "Valor inválido para " + target + ". Valores permitidos: [" + allowedValues + "]";
		}
		return "Valor o formato inválido para " + target;
	}

	private <T extends Throwable> T findCause(Throwable throwable, Class<T> type) {
		Throwable current = throwable;
		while (current != null) {
			if (type.isInstance(current)) {
				return type.cast(current);
			}
			current = current.getCause();
		}
		return null;
	}

}
