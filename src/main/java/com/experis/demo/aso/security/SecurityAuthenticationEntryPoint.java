package com.experis.demo.aso.security;

import com.experis.demo.aso.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
public class SecurityAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final SecurityErrorResponseWriter errorWriter;

	public SecurityAuthenticationEntryPoint(SecurityErrorResponseWriter errorWriter) {
		this.errorWriter = errorWriter;
	}

	@Override
	public void commence(
			HttpServletRequest request,
			HttpServletResponse response,
			AuthenticationException authException
	) throws IOException {
		Object jwtError = request.getAttribute(JwtAuthenticationFilter.JWT_ERROR_ATTRIBUTE);
		String message = jwtError instanceof String msg ? msg : null;
		errorWriter.write(request, response, ErrorCode.ASO_UNAUTHORIZED, message);
	}

}
