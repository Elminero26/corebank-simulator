package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "ReconciliationJobDetailResponse", description = "Resumen y detalle fila por fila de una ejecución de conciliación Batch")
public record ReconciliationJobDetailResponse(

		@Schema(description = "Métricas y resumen de la ejecución del Job")
		ReconciliationJobResponse summary,

		@Schema(description = "Registros de auditoría generados durante el Job")
		List<ReconciliationRecordResponse> records

) {
}
