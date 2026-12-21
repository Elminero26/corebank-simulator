package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.AuthTokenResponse;
import com.experis.demo.aso.dto.ErrorResponse;
import com.experis.demo.aso.dto.LoginRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(
		name = "Autenticación (Capa ASO)",
		description = "Emisión de tokens JWT para autenticar las operaciones de la API Corebank"
)
@RequestMapping(path = "/v1/auth", produces = MediaType.APPLICATION_JSON_VALUE)
public interface AuthApi {

	String EXAMPLE_401_CREDENTIALS = """
			{
			  "code": "ASO_INVALID_CREDENTIALS",
			  "message": "Credenciales inválidas: usuario o contraseña incorrectos",
			  "status": 401,
			  "error": "Unauthorized",
			  "timestamp": "2026-12-21T12:00:00Z",
			  "path": "/v1/auth/login",
			  "traceId": "trc-1a2b3c4d5e6f",
			  "errors": []
			}
			""";

	@Operation(
			summary = "Iniciar sesión y obtener token JWT",
			description = "Valida las credenciales contra BBDD (BCrypt) y devuelve un JWT Bearer con los roles del usuario (ROLE_USER o ROLE_ADMIN)."
	)
	@SecurityRequirements
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Autenticación exitosa; devuelve el token JWT",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = AuthTokenResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Faltan usuario o contraseña",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Usuario o contraseña incorrectos",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InvalidCredentials", value = EXAMPLE_401_CREDENTIALS)
					)
			)
	})
	@PostMapping(path = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
	ResponseEntity<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request);

}
