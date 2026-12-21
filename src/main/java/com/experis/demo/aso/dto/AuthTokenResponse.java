package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "AuthTokenResponse", description = "Respuesta con el token JWT emitido tras autenticarse")
public record AuthTokenResponse(

		@Schema(description = "Token JWT firmado (enviar como 'Authorization: Bearer <accessToken>')")
		String accessToken,

		@Schema(description = "Tipo de token", example = "Bearer")
		String tokenType,

		@Schema(description = "Tiempo de validez del token en segundos", example = "3600")
		long expiresIn,

		@Schema(description = "Usuario autenticado", example = "user")
		String username,

		@Schema(description = "Roles asignados al usuario", example = "[\"ROLE_USER\"]")
		List<String> roles

) {
}
