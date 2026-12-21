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

@Schema(name = "CreateTransferRequest", description = "Payload de entrada para ejecutar una transferencia atómica entre dos cuentas")
public record CreateTransferRequest(

		@Schema(
				description = "Número de cuenta o IBAN de origen (se descontará el importe)",
				example = "ES9121000418450200051332",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "La cuenta origen es obligatoria")
		@Pattern(
				regexp = "^[A-Z0-9]{10,34}$",
				message = "La cuenta origen debe tener entre 10 y 34 caracteres alfanuméricos en mayúsculas"
		)
		String sourceAccountNumber,

		@Schema(
				description = "Número de cuenta o IBAN de destino (se abonará el importe)",
				example = "ES7921000813610123456789",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "La cuenta destino es obligatoria")
		@Pattern(
				regexp = "^[A-Z0-9]{10,34}$",
				message = "La cuenta destino debe tener entre 10 y 34 caracteres alfanuméricos en mayúsculas"
		)
		String destinationAccountNumber,

		@Schema(
				description = "Importe a transferir (estrictamente positivo, máximo 2 decimales)",
				example = "150.00",
				minimum = "0.01",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotNull(message = "El importe es obligatorio")
		@DecimalMin(value = "0.01", inclusive = true, message = "El importe debe ser mayor o igual a 0.01")
		@Digits(integer = 15, fraction = 2, message = "El importe debe tener como máximo 15 enteros y 2 decimales")
		BigDecimal amount,

		@Schema(
				description = "Divisa de la transferencia en formato ISO 4217 (debe coincidir con ambas cuentas)",
				example = "EUR",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "La divisa es obligatoria")
		@Pattern(regexp = "^[A-Z]{3}$", message = "La divisa debe cumplir el formato ISO 4217 de 3 letras mayúsculas")
		String currency,

		@Schema(
				description = "Concepto de la transferencia",
				example = "Traspaso mensual ahorro",
				maxLength = 140,
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "El concepto es obligatorio")
		@Size(max = 140, message = "El concepto no puede superar los 140 caracteres")
		String concept,

		@Schema(
				description = "Canal de origen de la transferencia",
				example = "MOBILE",
				maxLength = 30,
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotBlank(message = "El canal de origen es obligatorio")
		@Size(max = 30, message = "El canal de origen no puede superar los 30 caracteres")
		String channel,

		@Schema(
				description = "Fecha de operación (opcional; si se omite se usa la fecha actual UTC)",
				example = "2026-12-21",
				requiredMode = Schema.RequiredMode.NOT_REQUIRED
		)
		LocalDate operationDate,

		@Schema(
				description = "Referencia externa opcional (máximo 50 caracteres)",
				example = "TRF-CLIENT-001",
				maxLength = 50,
				requiredMode = Schema.RequiredMode.NOT_REQUIRED
		)
		@Size(max = 50, message = "La referencia no puede superar los 50 caracteres")
		String reference

) {
}
