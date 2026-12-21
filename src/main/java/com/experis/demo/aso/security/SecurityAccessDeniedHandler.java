package com.experis.demo.aso.security;

import com.experis.demo.aso.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class SecurityAccessDeniedHandler implements AccessDeniedHandler {

	private final SecurityErrorResponseWriter errorWriter;

	public SecurityAccessDeniedHandler(SecurityErrorResponseWriter errorWriter) {
		this.errorWriter = errorWriter;
	}

	@Override
	public void handle(
			HttpServletRequest request,
			HttpServletResponse response,
			AccessDeniedException accessDeniedException
	) throws IOException {
		errorWriter.write(request, response, ErrorCode.ASO_FORBIDDEN, null);
	}

}
