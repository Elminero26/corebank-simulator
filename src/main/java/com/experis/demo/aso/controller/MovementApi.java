package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.ErrorResponse;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(
		name = "Movimientos (Capa ASO)",
		description = "Contrato REST de la Capa ASO para el alta y consulta de movimientos bancarios"
)
@RequestMapping(path = "/api/v1/movements", produces = MediaType.APPLICATION_JSON_VALUE)
public interface MovementApi {

	String EXAMPLE_400_VALIDATION = """
			{
			  "code": "ASO_VALIDATION_ERROR",
			  "message": "La solicitud contiene campos obligatorios ausentes o con formato inválido",
			  "status": 400,
			  "error": "Bad Request",
			  "timestamp": "2026-12-18T10:20:00Z",
			  "path": "/api/v1/movements",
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
			  "timestamp": "2026-12-18T10:20:00Z",
			  "path": "/api/v1/movements",
			  "traceId": "trc-9a1b2c3d4e5f",
			  "errors": []
			}
			""";

	String EXAMPLE_404_MOVEMENT = """
			{
			  "code": "ASO_MOVEMENT_NOT_FOUND",
			  "message": "No se encontró el movimiento con identificador: MOV-8f3c2d9a-41b0-4b88-9c6d-1f4e5a6b7c8d",
			  "status": 404,
			  "error": "Not Found",
			  "timestamp": "2026-12-18T10:20:00Z",
			  "path": "/api/v1/movements/MOV-8f3c2d9a-41b0-4b88-9c6d-1f4e5a6b7c8d",
			  "traceId": "trc-7c6d5e4f3a2b",
			  "errors": []
			}
			""";

	String EXAMPLE_422_FUNDS = """
			{
			  "code": "APX_INSUFFICIENT_FUNDS",
			  "message": "Fondos insuficientes en la cuenta ES7921000813610123456789: saldo disponible 50.00 EUR, importe solicitado 200.00 EUR",
			  "status": 422,
			  "error": "Unprocessable Content",
			  "timestamp": "2026-12-18T10:20:00Z",
			  "path": "/api/v1/movements",
			  "traceId": "trc-1a2b3c4d5e6f",
			  "errors": []
			}
			""";

	String EXAMPLE_500_INTERNAL = """
			{
			  "code": "ASO_INTERNAL_ERROR",
			  "message": "Error interno al procesar la solicitud en la Capa ASO/APX",
			  "status": 500,
			  "error": "Internal Server Error",
			  "timestamp": "2026-12-18T10:20:00Z",
			  "path": "/api/v1/movements",
			  "traceId": "trc-f0e1d2c3b4a5",
			  "errors": []
			}
			""";

	@Operation(
			summary = "Registrar un nuevo movimiento",
			description = "Valida el contrato ASO y ejecuta la lógica de negocio APX: verifica cuenta activa, divisa, fondos disponibles, calcula el nuevo saldo y persiste el movimiento en BBDD."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "201",
					description = "Movimiento contabilizado y persistido correctamente",
					headers = @Header(
							name = "Location",
							description = "URI del movimiento creado",
							schema = @Schema(type = "string", example = "http://localhost:8080/api/v1/movements/MOV-1234")
					),
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = MovementResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Error de validación en campos obligatorios o formato del payload",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "ValidationError", value = EXAMPLE_400_VALIDATION)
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
			),
			@ApiResponse(
					responseCode = "422",
					description = "Regla de negocio incumplida en Capa APX (fondos insuficientes, cuenta inactiva o divisa incompatible)",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InsufficientFunds", value = EXAMPLE_422_FUNDS)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Error interno en la Capa ASO/APX",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InternalError", value = EXAMPLE_500_INTERNAL)
					)
			)
	})
	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	ResponseEntity<MovementResponse> createMovement(@Valid @RequestBody CreateMovementRequest request);

	@Operation(
			summary = "Consultar listado de movimientos",
			description = "Devuelve los movimientos registrados en la Capa ASO con soporte de filtros opcionales por cuenta, tipo y estado."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Consulta ejecutada correctamente",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = MovementListResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Parámetros de consulta inválidos",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InvalidQueryParam", value = EXAMPLE_400_VALIDATION)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Error interno en la Capa ASO/APX",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InternalError", value = EXAMPLE_500_INTERNAL)
					)
			)
	})
	@GetMapping
	ResponseEntity<MovementListResponse> listMovements(
			@Parameter(
					description = "Filtrar por número de cuenta o IBAN exacto",
					example = "ES9121000418450200051332"
			)
			@RequestParam(required = false)
			@Pattern(
					regexp = "^[A-Z0-9]{10,34}$",
					message = "El número de cuenta debe tener entre 10 y 34 caracteres alfanuméricos en mayúsculas"
			)
			String accountNumber,

			@Parameter(description = "Filtrar por tipo de movimiento (DEBIT o CREDIT)", example = "DEBIT")
			@RequestParam(required = false)
			MovementType movementType,

			@Parameter(description = "Filtrar por estado operativo del movimiento", example = "POSTED")
			@RequestParam(required = false)
			MovementStatus status
	);

	@Operation(
			summary = "Consultar detalle de un movimiento",
			description = "Obtiene el detalle completo de un movimiento bancario a partir de su identificador único."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Movimiento encontrado",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = MovementResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Identificador de movimiento inválido",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InvalidMovementId", value = EXAMPLE_400_VALIDATION)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Movimiento no encontrado",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "MovementNotFound", value = EXAMPLE_404_MOVEMENT)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Error interno en la Capa ASO/APX",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InternalError", value = EXAMPLE_500_INTERNAL)
					)
			)
	})
	@GetMapping("/{movementId}")
	ResponseEntity<MovementResponse> getMovementById(
			@Parameter(
					description = "Identificador único del movimiento",
					example = "MOV-8f3c2d9a-41b0-4b88-9c6d-1f4e5a6b7c8d",
					required = true
			)
			@PathVariable
			@NotBlank(message = "El identificador del movimiento es obligatorio")
			String movementId
	);

}
