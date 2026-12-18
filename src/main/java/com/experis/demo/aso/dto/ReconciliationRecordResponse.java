package com.experis.demo.aso.dto;

import com.experis.demo.lrba.entity.ReconciliationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Schema(name = "ReconciliationRecordResponse", description = "Detalle de auditoría de una fila procesada por el Job de conciliación")
public record ReconciliationRecordResponse(

		@Schema(description = "Identificador del registro de auditoría", example = "1")
		Long id,

		@Schema(description = "Referencia externa del movimiento en el CSV", example = "BATCH-20261218-001")
		String reference,

		@Schema(description = "Número de cuenta o IBAN", example = "ES9121000418450200051332")
		String accountNumber,

		@Schema(description = "Tipo de movimiento leído del CSV", example = "CREDIT")
		String movementType,

		@Schema(description = "Importe parseado de la fila", example = "300.00")
		BigDecimal amount,

		@Schema(description = "Divisa leída del CSV", example = "EUR")
		String currency,

		@Schema(description = "Resultado de la conciliación", example = "CONCILED")
		ReconciliationStatus status,

		@Schema(description = "ID del movimiento creado en APX (solo cuando status=CONCILED)", example = "MOV-8f3c2d9a-41b0-4b88-9c6d-1f4e5a6b7c8d", nullable = true)
		String movementId,

		@Schema(description = "Motivo o resultado detallado del procesamiento", example = "Movimiento conciliado y contabilizado (saldo resultante: 1300.00 EUR)")
		String reason,

		@Schema(description = "Marca temporal UTC del procesamiento", example = "2026-12-18T12:15:00Z")
		OffsetDateTime processedAt

) {
}
