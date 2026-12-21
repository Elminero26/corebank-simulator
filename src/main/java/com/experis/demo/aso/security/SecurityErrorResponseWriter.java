package com.experis.demo.aso.security;

import com.experis.demo.aso.dto.ErrorResponse;
import com.experis.demo.aso.exception.ErrorCode;
import com.experis.demo.aso.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class SecurityErrorResponseWriter {

	private static final Logger log = LoggerFactory.getLogger(SecurityErrorResponseWriter.class);

	private final ObjectMapper objectMapper;

	public SecurityErrorResponseWriter(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public void write(
			HttpServletRequest request,
			HttpServletResponse response,
			ErrorCode errorCode,
			String customMessage
	) throws IOException {
		HttpStatus status = errorCode.httpStatus();
		String message = (customMessage != null && !customMessage.isBlank())
				? customMessage
				: errorCode.defaultMessage();
		String traceId = resolveTraceId(request);
		String path = request.getRequestURI();

		log.warn("traceId={} status={} code={} path={} message={}",
				traceId, status.value(), errorCode.code(), path, message);

		ErrorResponse body = new ErrorResponse(
				errorCode.code(),
				message,
				status.value(),
				status.getReasonPhrase(),
				OffsetDateTime.now(ZoneOffset.UTC),
				path,
				traceId,
				List.of()
		);

		response.setStatus(status.value());
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setHeader(GlobalExceptionHandler.CORRELATION_ID_HEADER, traceId);
		response.getWriter().write(objectMapper.writeValueAsString(body));
	}

	private String resolveTraceId(HttpServletRequest request) {
		String headerValue = request.getHeader(GlobalExceptionHandler.CORRELATION_ID_HEADER);
		if (headerValue != null && !headerValue.isBlank()) {
			return headerValue.trim();
		}
		return "trc-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
	}

}
