package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

@Schema(name = "ErrorResponse", description = "Estructura estándar y homogénea de respuesta de error en Corebank (Capa ASO/APX)")
public record ErrorResponse(

		@Schema(description = "Código funcional homogéneo del error", example = "ASO_VALIDATION_ERROR")
		String code,

		@Schema(description = "Mensaje claro y comprensible del error", example = "La solicitud contiene campos obligatorios ausentes o con formato inválido")
		String message,

		@Schema(description = "Código de estado HTTP numérico", example = "400")
		int status,

		@Schema(description = "Descripción estándar del estado HTTP", example = "Bad Request")
		String error,

		@Schema(description = "Marca temporal UTC del error en formato ISO-8601", example = "2026-12-18T10:20:00Z")
		OffsetDateTime timestamp,

		@Schema(description = "Ruta del recurso invocado", example = "/api/v1/movements")
		String path,

		@Schema(description = "Identificador de trazabilidad para correlacionar con logs del servidor", example = "trc-8f3c2d9a41b0")
		String traceId,

		@Schema(description = "Lista detallada de errores de validación por campo (vacía si no aplica)")
		List<FieldErrorDetail> errors

) {
}
