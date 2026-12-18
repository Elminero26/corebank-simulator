package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.ErrorResponse;
import com.experis.demo.aso.dto.ReconciliationJobDetailResponse;
import com.experis.demo.aso.dto.ReconciliationJobResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(
		name = "Conciliación Batch (Capa LRBA)",
		description = "Ejecución, tolerancia a fallos (SkipPolicy + error_report.csv) y consulta de auditoría del Job Spring Batch"
)
@RequestMapping(path = "/api/v1/batch/reconciliation", produces = MediaType.APPLICATION_JSON_VALUE)
public interface ReconciliationBatchApi {

	String EXAMPLE_400_BATCH_INPUT = """
			{
			  "code": "LRBA_INVALID_BATCH_INPUT",
			  "message": "El recurso CSV 'classpath:batch/no-existe.csv' no existe o no se puede leer",
			  "status": 400,
			  "error": "Bad Request",
			  "timestamp": "2026-12-18T12:15:00Z",
			  "path": "/api/v1/batch/reconciliation/run",
			  "traceId": "trc-4a5b6c7d8e9f",
			  "errors": []
			}
			""";

	String EXAMPLE_404_JOB = """
			{
			  "code": "LRBA_JOB_EXECUTION_NOT_FOUND",
			  "message": "No se encontró ninguna ejecución del Job de conciliación con ID: 999",
			  "status": 404,
			  "error": "Not Found",
			  "timestamp": "2026-12-18T12:15:00Z",
			  "path": "/api/v1/batch/reconciliation/999",
			  "traceId": "trc-1b2c3d4e5f6a",
			  "errors": []
			}
			""";

	@Operation(
			summary = "Lanzar Job de conciliación CSV (LRBA Batch)",
			description = "Ejecuta el Job Spring Batch leyendo el CSV indicado (o el CSV de muestra por defecto), saltando registros corruptos hasta el skipLimit, detectando duplicados y generando error_report.csv."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Job ejecutado (revisar status COMPLETED/FAILED, skipCount y errorReportPath)",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ReconciliationJobResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Recurso CSV inexistente o no legible",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "InvalidBatchInput", value = EXAMPLE_400_BATCH_INPUT)
					)
			)
	})
	@PostMapping("/run")
	ResponseEntity<ReconciliationJobResponse> runReconciliation(
			@Parameter(
					description = "Ruta Spring Resource del CSV (si se omite, usa classpath:batch/reconciliation-sample.csv)",
					example = "classpath:batch/reconciliation-sample.csv"
			)
			@RequestParam(required = false)
			String inputResource
	);

	@Operation(
			summary = "Consultar detalle de una ejecución Batch",
			description = "Devuelve las métricas de la ejecución y el detalle fila por fila (CONCILED, DUPLICATE, REJECTED) persistido en reconciliation_records."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Detalle de ejecución encontrado",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ReconciliationJobDetailResponse.class)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Ejecución de Job no encontrada",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "JobExecutionNotFound", value = EXAMPLE_404_JOB)
					)
			)
	})
	@GetMapping("/{jobExecutionId}")
	ResponseEntity<ReconciliationJobDetailResponse> getExecutionDetail(
			@Parameter(description = "ID de ejecución del Job en Spring Batch", example = "1", required = true)
			@PathVariable
			@Positive(message = "El identificador de ejecución debe ser un número positivo")
			Long jobExecutionId
	);

	@Operation(
			summary = "Descargar informe CSV de incidencias (error_report.csv)",
			description = "Descarga el archivo error_report.csv generado para una ejecución del Job con los registros corruptos saltados (SKIP_READ, SKIP_PROCESS) y los rechazos de negocio (BUSINESS_REJECTED)."
	)
	@ApiResponses({
			@ApiResponse(
					responseCode = "200",
					description = "Archivo error_report.csv generado",
					content = @Content(mediaType = "text/csv")
			),
			@ApiResponse(
					responseCode = "404",
					description = "Ejecución o informe CSV no encontrado",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponse.class),
							examples = @ExampleObject(name = "JobExecutionNotFound", value = EXAMPLE_404_JOB)
					)
			)
	})
	@GetMapping(path = "/{jobExecutionId}/error-report", produces = "text/csv;charset=UTF-8")
	ResponseEntity<String> downloadErrorReport(
			@Parameter(description = "ID de ejecución del Job en Spring Batch", example = "1", required = true)
			@PathVariable
			@Positive(message = "El identificador de ejecución debe ser un número positivo")
			Long jobExecutionId
	);

}
