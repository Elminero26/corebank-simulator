package com.experis.demo.aso.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

	public static final String ROLES_CLAIM = "roles";

	private final SecretKey signingKey;
	private final long expirationSeconds;
	private final String issuer;

	public JwtService(
			@Value("${corebank.security.jwt.secret}") String secret,
			@Value("${corebank.security.jwt.expiration-seconds:3600}") long expirationSeconds,
			@Value("${corebank.security.jwt.issuer:corebank-simulator-aso}") String issuer
	) {
		byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
		if (keyBytes.length < 32) {
			throw new IllegalArgumentException("corebank.security.jwt.secret debe tener al menos 32 bytes para HS256");
		}
		this.signingKey = Keys.hmacShaKeyFor(keyBytes);
		this.expirationSeconds = expirationSeconds;
		this.issuer = issuer;
	}

	public String generateToken(String username, Collection<String> roles) {
		Instant now = Instant.now();
		Instant expiration = now.plusSeconds(expirationSeconds);

		return Jwts.builder()
				.issuer(issuer)
				.subject(username)
				.claim(ROLES_CLAIM, List.copyOf(roles))
				.issuedAt(Date.from(now))
				.expiration(Date.from(expiration))
				.signWith(signingKey, Jwts.SIG.HS256)
				.compact();
	}

	public JwtPayload parseAndValidate(String token) {
		Claims claims = Jwts.parser()
				.verifyWith(signingKey)
				.requireIssuer(issuer)
				.build()
				.parseSignedClaims(token)
				.getPayload();

		String username = claims.getSubject();
		Object rawRoles = claims.get(ROLES_CLAIM);
		List<String> roles = rawRoles instanceof Collection<?> col
				? col.stream().map(Object::toString).toList()
				: List.of();

		return new JwtPayload(username, roles);
	}

	public long getExpirationSeconds() {
		return expirationSeconds;
	}

	public record JwtPayload(String username, List<String> roles) {
	}

}
