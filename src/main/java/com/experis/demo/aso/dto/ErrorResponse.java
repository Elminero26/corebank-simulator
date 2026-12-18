package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

@Schema(name = "ErrorResponse", description = "Estructura estándar de respuesta de error en la Capa ASO")
public record ErrorResponse(

		@Schema(description = "Código funcional de error", example = "ASO_VALIDATION_ERROR")
		String code,

		@Schema(description = "Mensaje descriptivo del error", example = "La solicitud contiene campos inválidos o incompletos")
		String message,

		@Schema(description = "Código de estado HTTP", example = "400")
		int status,

		@Schema(description = "Marca temporal del error en formato ISO-8601", example = "2026-12-18T10:20:00Z")
		OffsetDateTime timestamp,

		@Schema(description = "Ruta del recurso invocado", example = "/api/v1/movements")
		String path,

		@Schema(description = "Lista detallada de errores de validación por campo")
		List<FieldErrorDetail> errors

) {
}
