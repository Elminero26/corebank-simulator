package com.experis.demo.aso.dto;

import com.experis.demo.apx.entity.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Schema(name = "AccountResponse", description = "Información y saldo actual de una cuenta bancaria")
public record AccountResponse(

		@Schema(description = "Número de cuenta o IBAN", example = "ES9121000418450200051332")
		String accountNumber,

		@Schema(description = "Nombre del titular de la cuenta", example = "Cuenta Operativa Principal")
		String holderName,

		@Schema(description = "Divisa de la cuenta en formato ISO 4217", example = "EUR")
		String currency,

		@Schema(description = "Saldo disponible actual de la cuenta", example = "1000.00")
		BigDecimal balance,

		@Schema(description = "Estado operativo de la cuenta", example = "ACTIVE")
		AccountStatus status,

		@Schema(description = "Fecha y hora de última actualización del saldo", example = "2026-12-18T10:15:30Z")
		OffsetDateTime updatedAt

) {
}
