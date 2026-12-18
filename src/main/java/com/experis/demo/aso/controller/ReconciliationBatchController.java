package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.ReconciliationJobDetailResponse;
import com.experis.demo.aso.dto.ReconciliationJobResponse;
import com.experis.demo.aso.service.ReconciliationBatchService;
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

}
