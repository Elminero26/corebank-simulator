package com.experis.demo.lrba.entity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado de conciliación de una fila procesada por el Job LRBA")
public enum ReconciliationStatus {

	@Schema(description = "Movimiento válido contabilizado en APX y conciliado correctamente")
	CONCILED,

	@Schema(description = "Movimiento descartado por referencia duplicada (en el CSV o ya registrada en BBDD)")
	DUPLICATE,

	@Schema(description = "Movimiento rechazado por error de formato o regla de negocio APX")
	REJECTED

}
