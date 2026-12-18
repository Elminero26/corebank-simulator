package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(name = "CreateMovementRequest", description = "Payload de entrada para registrar un nuevo movimiento bancario")
public record CreateMovementRequest(

		@Schema(
				description = "Número de cuenta o IBAN de origen/destino (10 a 34 caracteres alfanuméricos en mayúsculas)",
				example = "ES9121000418450200051332",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "El número de cuenta es obligatorio")
		@Pattern(
				regexp = "^[A-Z0-9]{10,34}$",
				message = "El número de cuenta debe tener entre 10 y 34 caracteres alfanuméricos en mayúsculas"
		)
		String accountNumber,

		@Schema(
				description = "Tipo de movimiento bancario",
				example = "DEBIT",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotNull(message = "El tipo de movimiento es obligatorio")
		MovementType movementType,

		@Schema(
				description = "Importe del movimiento (estrictamente positivo, máximo 2 decimales)",
				example = "150.75",
				minimum = "0.01",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotNull(message = "El importe es obligatorio")
		@DecimalMin(value = "0.01", inclusive = true, message = "El importe debe ser mayor o igual a 0.01")
		@Digits(integer = 15, fraction = 2, message = "El importe debe tener como máximo 15 enteros y 2 decimales")
		BigDecimal amount,

		@Schema(
				description = "Divisa en formato ISO 4217 (3 letras mayúsculas)",
				example = "EUR",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "La divisa es obligatoria")
		@Pattern(regexp = "^[A-Z]{3}$", message = "La divisa debe cumplir el formato ISO 4217 de 3 letras mayúsculas")
		String currency,

		@Schema(
				description = "Fecha de operación del movimiento (formato ISO yyyy-MM-dd)",
				example = "2026-12-18",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotNull(message = "La fecha de operación es obligatoria")
		LocalDate operationDate,

		@Schema(
				description = "Fecha valor del movimiento (si se omite, se asume la fecha de operación)",
				example = "2026-12-18",
				requiredMode = Schema.RequiredMode.NOT_REQUIRED
		)
		LocalDate valueDate,

		@Schema(
				description = "Concepto o descripción del movimiento",
				example = "Pago recibo suministro eléctrico",
				maxLength = 140,
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "El concepto es obligatorio")
		@Size(max = 140, message = "El concepto no puede superar los 140 caracteres")
		String concept,

		@Schema(
				description = "Canal de origen de la operación",
				example = "MOBILE",
				maxLength = 30,
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "El canal de origen es obligatorio")
		@Size(max = 30, message = "El canal de origen no puede superar los 30 caracteres")
		String channel,

		@Schema(
				description = "Referencia externa u operativa opcional",
				example = "REF-20261218-0001",
				maxLength = 64,
				requiredMode = Schema.RequiredMode.NOT_REQUIRED
		)
		@Size(max = 64, message = "La referencia no puede superar los 64 caracteres")
		String reference

) {
}
