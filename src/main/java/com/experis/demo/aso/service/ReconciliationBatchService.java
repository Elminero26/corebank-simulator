package com.experis.demo.aso.service;

import com.experis.demo.aso.dto.ReconciliationJobDetailResponse;
import com.experis.demo.aso.dto.ReconciliationJobResponse;

public interface ReconciliationBatchService {

	ReconciliationJobResponse runReconciliation(String inputResource);

	ReconciliationJobDetailResponse getExecutionDetail(Long jobExecutionId);

	String getErrorReportCsv(Long jobExecutionId);

}
