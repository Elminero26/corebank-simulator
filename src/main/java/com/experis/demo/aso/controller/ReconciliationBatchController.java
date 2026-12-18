package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.ReconciliationJobDetailResponse;
import com.experis.demo.aso.dto.ReconciliationJobResponse;
import com.experis.demo.aso.service.ReconciliationBatchService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
public class ReconciliationBatchController implements ReconciliationBatchApi {

	private final ReconciliationBatchService reconciliationBatchService;

	public ReconciliationBatchController(ReconciliationBatchService reconciliationBatchService) {
		this.reconciliationBatchService = reconciliationBatchService;
	}

	@Override
	public ResponseEntity<ReconciliationJobResponse> runReconciliation(String inputResource) {
		return ResponseEntity.ok(reconciliationBatchService.runReconciliation(inputResource));
	}

	@Override
	public ResponseEntity<ReconciliationJobDetailResponse> getExecutionDetail(Long jobExecutionId) {
		return ResponseEntity.ok(reconciliationBatchService.getExecutionDetail(jobExecutionId));
	}

	@Override
	public ResponseEntity<String> downloadErrorReport(Long jobExecutionId) {
		String csv = reconciliationBatchService.getErrorReportCsv(jobExecutionId);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentDisposition(ContentDisposition.attachment().filename("error_report.csv").build());
		return ResponseEntity.ok()
				.headers(headers)
				.contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
				.body(csv);
	}

}
