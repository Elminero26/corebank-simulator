package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "LoginRequest", description = "Credenciales de acceso para obtener un token JWT")
public record LoginRequest(

		@Schema(
				description = "Nombre de usuario (demo: 'user' para ROLE_USER, 'admin' para ROLE_ADMIN)",
				example = "user",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "El nombre de usuario es obligatorio")
		String username,

		@Schema(
				description = "Contraseña del usuario (demo: 'user123' o 'admin123')",
				example = "user123",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "La contraseña es obligatoria")
		String password

) {
}
