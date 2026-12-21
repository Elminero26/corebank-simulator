package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Schema(name = "TransferResponse", description = "Resultado de una transferencia atómica con los dos asientos contables (origen y destino)")
public record TransferResponse(

		@Schema(description = "Identificador único de la transferencia", example = "TRF-8f3c2d9a-41b0-4b88-9c6d-1f4e5a6b7c8d")
		String transferId,

		@Schema(description = "Estado final de la transferencia", example = "COMPLETED")
		String status,

		@Schema(description = "Importe transferido", example = "150.00")
		BigDecimal amount,

		@Schema(description = "Divisa de la operación", example = "EUR")
		String currency,

		@Schema(description = "Concepto de la transferencia", example = "Traspaso mensual ahorro")
		String concept,

		@Schema(description = "Canal de origen", example = "MOBILE")
		String channel,

		@Schema(description = "Fecha de operación", example = "2026-12-21")
		LocalDate operationDate,

		@Schema(description = "Marca temporal UTC de ejecución", example = "2026-12-21T13:30:00Z")
		OffsetDateTime executedAt,

		@Schema(description = "Movimiento de cargo (DEBIT) contabilizado en la cuenta origen")
		MovementResponse sourceMovement,

		@Schema(description = "Movimiento de abono (CREDIT) contabilizado en la cuenta destino")
		MovementResponse destinationMovement

) {
}
