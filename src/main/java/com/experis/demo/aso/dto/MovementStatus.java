package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Estado operativo del movimiento")
public enum MovementStatus {

	@Schema(description = "Movimiento registrado y pendiente de contabilización")
	PENDING,

	@Schema(description = "Movimiento contabilizado en el core bancario")
	POSTED,

	@Schema(description = "Movimiento rechazado")
	REJECTED

}
