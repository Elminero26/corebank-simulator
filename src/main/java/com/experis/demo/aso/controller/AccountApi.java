package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.AccountListResponse;
import com.experis.demo.aso.dto.AccountResponse;
import com.experis.demo.aso.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(
		name = "Cuentas y Saldos (Capa ASO)",
		description = "Consulta de cuentas bancarias y saldos actuales gestionados por la Capa APX"
)
@RequestMapping(path = "/api/v1/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
public interface AccountApi {

	@Operation(
			summary = "Listar cuentas bancarias",
			description = "Devuelve todas las cuentas registradas con su saldo disponible y estado operativo."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Listado obtenido correctamente",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = AccountListResponse.class)
					)
			)
	})
	@GetMapping
	ResponseEntity<AccountListResponse> listAccounts();

	@Operation(
			summary = "Consultar cuenta y saldo por número de cuenta",
			description = "Obtiene el saldo disponible, divisa y estado de una cuenta bancaria."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Cuenta encontrada",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = AccountResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Formato de número de cuenta inválido",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Cuenta bancaria no encontrada",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class)
					)
			)
	})
	@GetMapping("/{accountNumber}")
	ResponseEntity<AccountResponse> getAccountByNumber(
			@Parameter(
					description = "Número de cuenta o IBAN",
					example = "ES9121000418450200051332",
					required = true
			)
			@PathVariable
			@Pattern(
					regexp = "^[A-Z0-9]{10,34}$",
					message = "El número de cuenta debe tener entre 10 y 34 caracteres alfanuméricos en mayúsculas"
			)
			String accountNumber
	);

}
