package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(name = "ReconciliationJobResponse", description = "Resumen de ejecución de un Job de conciliación LRBA")
public record ReconciliationJobResponse(

		@Schema(description = "Identificador único de la ejecución del Job en Spring Batch", example = "1")
		Long jobExecutionId,

		@Schema(description = "Nombre del Job ejecutado", example = "reconciliationJob")
		String jobName,

		@Schema(description = "Estado final de la ejecución en Spring Batch", example = "COMPLETED")
		String status,

		@Schema(description = "Recurso CSV procesado", example = "classpath:batch/reconciliation-sample.csv")
		String inputResource,

		@Schema(description = "Número de filas leídas válidamente por el Reader", example = "13")
		long readCount,

		@Schema(description = "Número de filas escritas en el paso", example = "12")
		long writeCount,

		@Schema(description = "Número de registros corruptos saltados por la SkipPolicy (READ + PROCESS)", example = "2")
		long skipCount,

		@Schema(description = "Número de commits de chunks realizados", example = "3")
		long commitCount,

		@Schema(description = "Filas conciliadas y contabilizadas en BBDD", example = "7")
		long conciledCount,

		@Schema(description = "Filas descartadas por duplicidad (CSV o BBDD)", example = "1")
		long duplicateCount,

		@Schema(description = "Filas rechazadas (corruptas saltadas + reglas de negocio APX)", example = "6")
		long rejectedCount,

		@Schema(description = "Ruta en disco del informe de incidencias error_report.csv generado", example = "target/batch-reports/error_report.csv")
		String errorReportPath,

		@Schema(description = "Fecha/hora de inicio del Job", example = "2026-12-18T12:15:00")
		LocalDateTime startedAt,

		@Schema(description = "Fecha/hora de finalización del Job", example = "2026-12-18T12:15:01")
		LocalDateTime finishedAt

) {
}
