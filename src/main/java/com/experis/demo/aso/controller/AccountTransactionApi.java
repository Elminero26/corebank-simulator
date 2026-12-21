package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.ErrorResponse;
import com.experis.demo.aso.dto.PagedMovementResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(
		name = "Cuentas y Saldos (Capa ASO)",
		description = "Consulta de cuentas bancarias, saldos y transacciones filtradas/paginadas"
)
@RequestMapping(path = "/v1/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
public interface AccountTransactionApi {

	String EXAMPLE_400_FILTER = """
			{
			  "code": "ASO_INVALID_PARAMETER",
			  "message": "La fecha 'from' (2026-12-25) no puede ser posterior a la fecha 'to' (2026-12-18)",
			  "status": 400,
			  "error": "Bad Request",
			  "timestamp": "2026-12-21T12:00:00Z",
			  "path": "/v1/accounts/ES9121000418450200051332/transactions",
			  "traceId": "trc-8f3c2d9a41b0",
			  "errors": [
			    { "field": "from", "message": "La fecha 'from' (2026-12-25) no puede ser posterior a la fecha 'to' (2026-12-18)", "rejectedValue": "2026-12-25" }
			  ]
			}
			""";

	String EXAMPLE_404_ACCOUNT = """
			{
			  "code": "APX_ACCOUNT_NOT_FOUND",
			  "message": "No se encontró la cuenta bancaria: ES0000000000000000000000",
			  "status": 404,
			  "error": "Not Found",
			  "timestamp": "2026-12-21T12:00:00Z",
			  "path": "/v1/accounts/ES0000000000000000000000/transactions",
			  "traceId": "trc-9a1b2c3d4e5f",
			  "errors": []
			}
			""";

	@Operation(
			summary = "Consultar transacciones de una cuenta con filtros avanzados y paginación",
			description = "Filtra los movimientos de una cuenta por rango de fechas (from/to), tipo (INGRESO/CARGO o CREDIT/DEBIT), importe mínimo (minAmount) y paginación Pageable (page, size, sort)."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Página de transacciones obtenida correctamente",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = PagedMovementResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Filtros o parámetros de ordenación/paginación inválidos",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InvalidFilter", value = EXAMPLE_400_FILTER)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Cuenta bancaria no encontrada",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "AccountNotFound", value = EXAMPLE_404_ACCOUNT)
					)
			)
	})
	@GetMapping("/{id}/transactions")
	ResponseEntity<PagedMovementResponse> getAccountTransactions(
			@Parameter(
					description = "Número de cuenta o IBAN",
					example = "ES9121000418450200051332",
					required = true
			)
			@PathVariable("id")
			@Pattern(
					regexp = "^[A-Z0-9]{10,34}$",
					message = "El número de cuenta debe tener entre 10 y 34 caracteres alfanuméricos en mayúsculas"
			)
			String accountId,

			@Parameter(description = "Fecha de operación inicial inclusive (yyyy-MM-dd)", example = "2026-12-01")
			@RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
			LocalDate from,

			@Parameter(description = "Fecha de operación final inclusive (yyyy-MM-dd)", example = "2026-12-31")
			@RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
			LocalDate to,

			@Parameter(
					description = "Tipo de movimiento (INGRESO o CARGO; también admite CREDIT o DEBIT)",
					schema = @Schema(allowableValues = { "INGRESO", "CARGO", "CREDIT", "DEBIT" }),
					example = "CARGO"
			)
			@RequestParam(required = false)
			String type,

			@Parameter(description = "Importe mínimo inclusive (>= 0.01)", example = "50.00")
			@RequestParam(required = false)
			@DecimalMin(value = "0.01", message = "El importe mínimo debe ser mayor o igual a 0.01")
			BigDecimal minAmount,

			@ParameterObject
			@PageableDefault(size = 10, sort = "operationDate", direction = Sort.Direction.DESC)
			Pageable pageable
	);

}
