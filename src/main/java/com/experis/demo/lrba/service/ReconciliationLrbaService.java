package com.experis.demo.lrba.service;

import com.experis.demo.aso.dto.ReconciliationJobDetailResponse;
import com.experis.demo.aso.dto.ReconciliationJobResponse;
import com.experis.demo.aso.dto.ReconciliationRecordResponse;
import com.experis.demo.aso.service.ReconciliationBatchService;
import com.experis.demo.lrba.config.ReconciliationBatchConfig;
import com.experis.demo.lrba.entity.ReconciliationRecordEntity;
import com.experis.demo.lrba.entity.ReconciliationStatus;
import com.experis.demo.lrba.exception.BatchExecutionException;
import com.experis.demo.lrba.exception.InvalidBatchInputException;
import com.experis.demo.lrba.exception.JobExecutionNotFoundException;
import com.experis.demo.lrba.repository.ReconciliationRecordRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

@Service
public class ReconciliationLrbaService implements ReconciliationBatchService {

	private final JobOperator jobOperator;
	private final JobRepository jobRepository;
	private final Job reconciliationJob;
	private final ReconciliationRecordRepository reconciliationRecordRepository;
	private final ErrorReportService errorReportService;
	private final ResourceLoader resourceLoader;
	private final String defaultInputResource;

	public ReconciliationLrbaService(
			JobOperator jobOperator,
			JobRepository jobRepository,
			@Qualifier("reconciliationJob") Job reconciliationJob,
			ReconciliationRecordRepository reconciliationRecordRepository,
			ErrorReportService errorReportService,
			ResourceLoader resourceLoader,
			@Value("${corebank.batch.reconciliation.default-input:classpath:batch/reconciliation-sample.csv}")
			String defaultInputResource
	) {
		this.jobOperator = jobOperator;
		this.jobRepository = jobRepository;
		this.reconciliationJob = reconciliationJob;
		this.reconciliationRecordRepository = reconciliationRecordRepository;
		this.errorReportService = errorReportService;
		this.resourceLoader = resourceLoader;
		this.defaultInputResource = defaultInputResource;
	}

	@Override
	public ReconciliationJobResponse runReconciliation(String inputResource) {
		String effectiveResource = (inputResource != null && !inputResource.isBlank())
				? inputResource.trim()
				: defaultInputResource;

		Resource resource = resourceLoader.getResource(effectiveResource);
		if (!resource.exists() || !resource.isReadable()) {
			throw new InvalidBatchInputException("El recurso CSV '" + effectiveResource + "' no existe o no se puede leer");
		}

		JobParameters parameters = new JobParametersBuilder()
				.addString(ReconciliationBatchConfig.PARAM_INPUT_RESOURCE, effectiveResource)
				.addString("runId", UUID.randomUUID().toString())
				.toJobParameters();

		try {
			JobExecution execution = jobOperator.start(reconciliationJob, parameters);
			return toSummary(execution, effectiveResource);
		}
		catch (Exception ex) {
			throw new BatchExecutionException("No se pudo ejecutar el Job de conciliación: " + ex.getMessage(), ex);
		}
	}

	@Override
	public ReconciliationJobDetailResponse getExecutionDetail(Long jobExecutionId) {
		JobExecution execution = jobRepository.getJobExecution(jobExecutionId);
		if (execution == null) {
			throw new JobExecutionNotFoundException(jobExecutionId);
		}

		String inputResource = execution.getJobParameters()
				.getString(ReconciliationBatchConfig.PARAM_INPUT_RESOURCE);
		ReconciliationJobResponse summary = toSummary(execution, inputResource);

		List<ReconciliationRecordResponse> records = reconciliationRecordRepository
				.findByJobExecutionIdOrderByIdAsc(jobExecutionId)
				.stream()
				.map(this::toRecordResponse)
				.toList();

		return new ReconciliationJobDetailResponse(summary, records);
	}

	@Override
	public String getErrorReportCsv(Long jobExecutionId) {
		if (jobRepository.getJobExecution(jobExecutionId) == null) {
			throw new JobExecutionNotFoundException(jobExecutionId);
		}
		return errorReportService.readExecutionReport(jobExecutionId);
	}

	private ReconciliationJobResponse toSummary(JobExecution execution, String inputResource) {
		Long executionId = execution.getId();
		long readCount = execution.getStepExecutions().stream().mapToLong(StepExecution::getReadCount).sum();
		long writeCount = execution.getStepExecutions().stream().mapToLong(StepExecution::getWriteCount).sum();
		long skipCount = execution.getStepExecutions().stream().mapToLong(StepExecution::getSkipCount).sum();
		long commitCount = execution.getStepExecutions().stream().mapToLong(StepExecution::getCommitCount).sum();

		long conciled = reconciliationRecordRepository.countByJobExecutionIdAndStatus(executionId, ReconciliationStatus.CONCILED);
		long duplicates = reconciliationRecordRepository.countByJobExecutionIdAndStatus(executionId, ReconciliationStatus.DUPLICATE);
		long rejected = reconciliationRecordRepository.countByJobExecutionIdAndStatus(executionId, ReconciliationStatus.REJECTED);

		String reportPath = errorReportService.hasExecutionReport(executionId)
				? errorReportService.getExecutionReportPath(executionId).toString()
				: null;

		return new ReconciliationJobResponse(
				executionId,
				execution.getJobInstance().getJobName(),
				execution.getStatus().name(),
				inputResource,
				readCount,
				writeCount,
				skipCount,
				commitCount,
				conciled,
				duplicates,
				rejected,
				reportPath,
				execution.getStartTime(),
				execution.getEndTime()
		);
	}

	private ReconciliationRecordResponse toRecordResponse(ReconciliationRecordEntity entity) {
		return new ReconciliationRecordResponse(
				entity.getId(),
				entity.getReference(),
				entity.getAccountNumber(),
				entity.getMovementType(),
				entity.getAmount(),
				entity.getCurrency(),
				entity.getStatus(),
				entity.getMovementId(),
				entity.getReason(),
				entity.getProcessedAt()
		);
	}

}
