package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Schema(name = "MovementResponse", description = "Representación de un movimiento bancario en la Capa ASO")
public record MovementResponse(

		@Schema(description = "Identificador único del movimiento", example = "MOV-8f3c2d9a-41b0-4b88-9c6d-1f4e5a6b7c8d")
		String movementId,

		@Schema(description = "Número de cuenta o IBAN asociado", example = "ES9121000418450200051332")
		String accountNumber,

		@Schema(description = "Tipo de movimiento bancario", example = "DEBIT")
		MovementType movementType,

		@Schema(description = "Importe del movimiento", example = "150.75")
		BigDecimal amount,

		@Schema(description = "Saldo resultante de la cuenta tras contabilizar el movimiento", example = "849.25")
		BigDecimal balanceAfter,

		@Schema(description = "Divisa en formato ISO 4217", example = "EUR")
		String currency,

		@Schema(description = "Fecha de operación", example = "2026-12-18")
		LocalDate operationDate,

		@Schema(description = "Fecha valor", example = "2026-12-18")
		LocalDate valueDate,

		@Schema(description = "Concepto o descripción del movimiento", example = "Pago recibo suministro eléctrico")
		String concept,

		@Schema(description = "Canal de origen", example = "MOBILE")
		String channel,

		@Schema(description = "Referencia externa opcional", example = "REF-20261218-0001")
		String reference,

		@Schema(description = "Estado operativo actual del movimiento", example = "POSTED")
		MovementStatus status,

		@Schema(description = "Fecha y hora de registro del movimiento en formato ISO-8601", example = "2026-12-18T10:15:30Z")
		OffsetDateTime createdAt

) {
}
