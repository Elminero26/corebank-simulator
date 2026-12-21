package com.experis.demo.aso.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("JwtService - Pruebas unitarias de firma, claims y expiración")
class JwtServiceTest {

	private static final String SECRET = "CorebankSimulatorUnitTestJwtSecretKey2026AtLeast32Bytes!";
	private static final String ISSUER = "corebank-test";

	@Test
	void shouldGenerateAndValidateTokenPreservingUsernameAndRoles() {
		JwtService jwtService = new JwtService(SECRET, 3600, ISSUER);

		String token = jwtService.generateToken("admin", List.of("ROLE_ADMIN", "ROLE_USER"));
		JwtService.JwtPayload payload = jwtService.parseAndValidate(token);

		assertThat(payload.username()).isEqualTo("admin");
		assertThat(payload.roles()).containsExactly("ROLE_ADMIN", "ROLE_USER");
		assertThat(jwtService.getExpirationSeconds()).isEqualTo(3600L);
	}

	@Test
	void shouldRejectTokenSignedWithDifferentSecret() {
		JwtService issuerService = new JwtService(SECRET, 3600, ISSUER);
		JwtService verifierService = new JwtService("DifferentSecretKeyForTamperingTest2026AtLeast32Bytes!!", 3600, ISSUER);

		String token = issuerService.generateToken("user", List.of("ROLE_USER"));

		assertThatThrownBy(() -> verifierService.parseAndValidate(token))
				.isInstanceOf(JwtException.class);
	}

	@Test
	void shouldRejectExpiredToken() {
		JwtService expiredJwtService = new JwtService(SECRET, -10, ISSUER);

		String expiredToken = expiredJwtService.generateToken("user", List.of("ROLE_USER"));

		assertThatThrownBy(() -> expiredJwtService.parseAndValidate(expiredToken))
				.isInstanceOf(ExpiredJwtException.class);
	}

	@Test
	void shouldRejectSecretShorterThan32Bytes() {
		assertThatThrownBy(() -> new JwtService("too-short-secret", 3600, ISSUER))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("32 bytes");
	}

}
