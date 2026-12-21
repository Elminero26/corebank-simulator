package com.experis.demo.aso.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	public static final String JWT_ERROR_ATTRIBUTE = "corebank.jwt.error";
	private static final String BEARER_PREFIX = "Bearer ";

	private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

	private final JwtService jwtService;

	public JwtAuthenticationFilter(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain
	) throws ServletException, IOException {
		String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
			filterChain.doFilter(request, response);
			return;
		}

		String token = authHeader.substring(BEARER_PREFIX.length()).trim();
		if (token.isEmpty()) {
			request.setAttribute(JWT_ERROR_ATTRIBUTE, "El token JWT está vacío");
			filterChain.doFilter(request, response);
			return;
		}

		try {
			JwtService.JwtPayload payload = jwtService.parseAndValidate(token);
			if (payload.username() != null && SecurityContextHolder.getContext().getAuthentication() == null) {
				List<SimpleGrantedAuthority> authorities = payload.roles().stream()
						.map(SimpleGrantedAuthority::new)
						.toList();

				UsernamePasswordAuthenticationToken authentication =
						new UsernamePasswordAuthenticationToken(payload.username(), null, authorities);
				authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
				SecurityContextHolder.getContext().setAuthentication(authentication);
			}
		}
		catch (ExpiredJwtException ex) {
			SecurityContextHolder.clearContext();
			request.setAttribute(JWT_ERROR_ATTRIBUTE, "El token JWT ha expirado; inicie sesión nuevamente");
			log.warn("JWT expirado en path={}: {}", request.getRequestURI(), ex.getMessage());
		}
		catch (JwtException | IllegalArgumentException ex) {
			SecurityContextHolder.clearContext();
			request.setAttribute(JWT_ERROR_ATTRIBUTE, "El token JWT es inválido o ha sido manipulado");
			log.warn("JWT inválido en path={}: {}", request.getRequestURI(), ex.getMessage());
		}

		filterChain.doFilter(request, response);
	}

}
