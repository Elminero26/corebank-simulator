package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.CreateTransferRequest;
import com.experis.demo.aso.dto.ErrorResponse;
import com.experis.demo.aso.dto.TransferResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(
		name = "Transferencias (Capa ASO)",
		description = "Ejecución de transferencias atómicas (@Transactional) entre cuentas bancarias"
)
@RequestMapping(path = "/v1/transfers", produces = MediaType.APPLICATION_JSON_VALUE)
public interface TransferApi {

	String EXAMPLE_400_TRANSFER = """
			{
			  "code": "ASO_VALIDATION_ERROR",
			  "message": "La solicitud contiene campos obligatorios ausentes o con formato inválido",
			  "status": 400,
			  "error": "Bad Request",
			  "timestamp": "2026-12-21T13:30:00Z",
			  "path": "/v1/transfers",
			  "traceId": "trc-8f3c2d9a41b0",
			  "errors": [
			    { "field": "amount", "message": "El importe es obligatorio", "rejectedValue": null }
			  ]
			}
			""";

	String EXAMPLE_404_ACCOUNT = """
			{
			  "code": "APX_ACCOUNT_NOT_FOUND",
			  "message": "No se encontró la cuenta bancaria: ES0000000000000000000000",
			  "status": 404,
			  "error": "Not Found",
			  "timestamp": "2026-12-21T13:30:00Z",
			  "path": "/v1/transfers",
			  "traceId": "trc-9a1b2c3d4e5f",
			  "errors": []
			}
			""";

	String EXAMPLE_422_TRANSFER = """
			{
			  "code": "APX_INSUFFICIENT_FUNDS",
			  "message": "Fondos insuficientes en la cuenta ES7921000813610123456789: saldo disponible 50.00 EUR, importe solicitado 200.00 EUR",
			  "status": 422,
			  "error": "Unprocessable Content",
			  "timestamp": "2026-12-21T13:30:00Z",
			  "path": "/v1/transfers",
			  "traceId": "trc-1a2b3c4d5e6f",
			  "errors": []
			}
			""";

	@Operation(
			summary = "Ejecutar transferencia atómica entre cuentas",
			description = "Descuenta el importe de la cuenta origen y lo abona en la cuenta destino dentro de una única transacción (@Transactional con bloqueo determinista anti-deadlock). Ante cualquier error hace rollback automático."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "201",
					description = "Transferencia ejecutada y contabilizada atómicamente en ambas cuentas",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = TransferResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Error de validación en los campos obligatorios o formato del payload",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "ValidationError", value = EXAMPLE_400_TRANSFER)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Cuenta origen o cuenta destino no encontrada",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "AccountNotFound", value = EXAMPLE_404_ACCOUNT)
					)
			),
			@ApiResponse(
					responseCode = "422",
					description = "Regla de negocio incumplida (misma cuenta, fondos insuficientes, cuenta inactiva o divisa incompatible)",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "BusinessRuleViolation", value = EXAMPLE_422_TRANSFER)
					)
			)
	})
	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	ResponseEntity<TransferResponse> executeTransfer(@Valid @RequestBody CreateTransferRequest request);

}
