package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.AuthTokenResponse;
import com.experis.demo.aso.dto.LoginRequest;
import com.experis.demo.aso.security.JwtService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController implements AuthApi {

	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;

	public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
	}

	@Override
	public ResponseEntity<AuthTokenResponse> login(LoginRequest request) {
		Authentication authentication = authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(request.username(), request.password())
		);

		List<String> roles = authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.filter(authority -> authority != null && authority.startsWith("ROLE_"))
				.sorted()
				.toList();

		String token = jwtService.generateToken(authentication.getName(), roles);

		return ResponseEntity.ok(new AuthTokenResponse(
				token,
				"Bearer",
				jwtService.getExpirationSeconds(),
				authentication.getName(),
				roles
		));
	}

}
