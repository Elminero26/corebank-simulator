package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "FieldErrorDetail", description = "Detalle de error de validación en un campo específico")
public record FieldErrorDetail(

		@Schema(description = "Nombre del campo que falló la validación", example = "amount")
		String field,

		@Schema(description = "Descripción del error de validación", example = "El importe es obligatorio")
		String message,

		@Schema(description = "Valor recibido que provocó el error", example = "null", nullable = true)
		Object rejectedValue

) {
}
