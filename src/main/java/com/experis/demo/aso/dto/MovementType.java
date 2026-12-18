package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tipo de movimiento bancario")
public enum MovementType {

	@Schema(description = "Cargo o débito sobre la cuenta")
	DEBIT,

	@Schema(description = "Abono o crédito sobre la cuenta")
	CREDIT

}
