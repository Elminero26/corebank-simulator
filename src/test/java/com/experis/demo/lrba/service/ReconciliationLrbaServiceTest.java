package com.experis.demo.lrba.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.experis.demo.aso.dto.ReconciliationJobDetailResponse;
import com.experis.demo.aso.dto.ReconciliationJobResponse;
import com.experis.demo.lrba.config.ReconciliationBatchConfig;
import com.experis.demo.lrba.entity.ReconciliationRecordEntity;
import com.experis.demo.lrba.entity.ReconciliationStatus;
import com.experis.demo.lrba.exception.BatchExecutionException;
import com.experis.demo.lrba.exception.InvalidBatchInputException;
import com.experis.demo.lrba.exception.JobExecutionNotFoundException;
import com.experis.demo.lrba.repository.ReconciliationRecordRepository;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReconciliationLrbaService - Pruebas unitarias de orquestación Batch")
class ReconciliationLrbaServiceTest {

	private static final String DEFAULT_CSV = "classpath:batch/reconciliation-sample.csv";

	@Mock
	private JobOperator jobOperator;

	@Mock
	private JobRepository jobRepository;

	@Mock
	private Job reconciliationJob;

	@Mock
	private ReconciliationRecordRepository reconciliationRecordRepository;

	@Mock
	private ErrorReportService errorReportService;

	@Mock
	private ResourceLoader resourceLoader;

	private ReconciliationLrbaService service;

	@BeforeEach
	void setUp() {
		service = new ReconciliationLrbaService(
				jobOperator,
				jobRepository,
				reconciliationJob,
				reconciliationRecordRepository,
				errorReportService,
				resourceLoader,
				DEFAULT_CSV
		);
	}

	@Test
	void shouldUseDefaultInputResourceWhenNullOrBlankAndReturnSummary() throws Exception {
		Resource resource = mock(Resource.class);
		when(resource.exists()).thenReturn(true);
		when(resource.isReadable()).thenReturn(true);
		when(resourceLoader.getResource(DEFAULT_CSV)).thenReturn(resource);

		JobExecution execution = sampleExecution(7L, DEFAULT_CSV);
		when(jobOperator.start(eq(reconciliationJob), any(JobParameters.class))).thenReturn(execution);
		when(reconciliationRecordRepository.countByJobExecutionIdAndStatus(7L, ReconciliationStatus.CONCILED)).thenReturn(5L);
		when(reconciliationRecordRepository.countByJobExecutionIdAndStatus(7L, ReconciliationStatus.DUPLICATE)).thenReturn(1L);
		when(reconciliationRecordRepository.countByJobExecutionIdAndStatus(7L, ReconciliationStatus.REJECTED)).thenReturn(2L);
		when(errorReportService.hasExecutionReport(7L)).thenReturn(true);
		when(errorReportService.getExecutionReportPath(7L)).thenReturn(Path.of("target/batch-reports/error_report_exec_7.csv"));

		ReconciliationJobResponse response = service.runReconciliation("   ");

		assertThat(response.jobExecutionId()).isEqualTo(7L);
		assertThat(response.status()).isEqualTo("COMPLETED");
		assertThat(response.readCount()).isEqualTo(8L);
		assertThat(response.writeCount()).isEqualTo(7L);
		assertThat(response.skipCount()).isEqualTo(1L);
		assertThat(response.commitCount()).isEqualTo(2L);
		assertThat(response.conciledCount()).isEqualTo(5L);
		assertThat(response.duplicateCount()).isEqualTo(1L);
		assertThat(response.rejectedCount()).isEqualTo(2L);
		assertThat(response.errorReportPath()).contains("error_report_exec_7.csv");

		ArgumentCaptor<JobParameters> paramsCaptor = ArgumentCaptor.forClass(JobParameters.class);
		verify(jobOperator).start(eq(reconciliationJob), paramsCaptor.capture());
		assertThat(paramsCaptor.getValue().getString(ReconciliationBatchConfig.PARAM_INPUT_RESOURCE)).isEqualTo(DEFAULT_CSV);
		assertThat(paramsCaptor.getValue().getString("runId")).isNotBlank();
	}

	@Test
	void shouldThrowInvalidBatchInputWhenResourceDoesNotExist() throws Exception {
		Resource missing = mock(Resource.class);
		when(missing.exists()).thenReturn(false);
		when(resourceLoader.getResource("classpath:batch/missing.csv")).thenReturn(missing);

		assertThatThrownBy(() -> service.runReconciliation("classpath:batch/missing.csv"))
				.isInstanceOf(InvalidBatchInputException.class)
				.hasMessageContaining("missing.csv");
		verify(jobOperator, never()).start(any(Job.class), any(JobParameters.class));
	}

	@Test
	void shouldWrapJobOperatorErrorsInBatchExecutionException() throws Exception {
		Resource resource = mock(Resource.class);
		when(resource.exists()).thenReturn(true);
		when(resource.isReadable()).thenReturn(true);
		when(resourceLoader.getResource(DEFAULT_CSV)).thenReturn(resource);
		when(jobOperator.start(eq(reconciliationJob), any(JobParameters.class)))
				.thenThrow(new RuntimeException("Batch engine down"));

		assertThatThrownBy(() -> service.runReconciliation(null))
				.isInstanceOf(BatchExecutionException.class)
				.hasMessageContaining("Batch engine down");
	}

	@Test
	void shouldReturnExecutionDetailWithRecordsWhenFound() {
		JobExecution execution = sampleExecution(10L, DEFAULT_CSV);
		when(jobRepository.getJobExecution(10L)).thenReturn(execution);
		when(reconciliationRecordRepository.countByJobExecutionIdAndStatus(10L, ReconciliationStatus.CONCILED)).thenReturn(1L);
		when(reconciliationRecordRepository.countByJobExecutionIdAndStatus(10L, ReconciliationStatus.DUPLICATE)).thenReturn(0L);
		when(reconciliationRecordRepository.countByJobExecutionIdAndStatus(10L, ReconciliationStatus.REJECTED)).thenReturn(0L);
		when(errorReportService.hasExecutionReport(10L)).thenReturn(false);

		ReconciliationRecordEntity record = new ReconciliationRecordEntity(
				10L, "REF-1", "ES9121000418450200051332", "CREDIT", new BigDecimal("100.00"), "EUR",
				ReconciliationStatus.CONCILED, "MOV-1", "OK", OffsetDateTime.now(ZoneOffset.UTC)
		);
		when(reconciliationRecordRepository.findByJobExecutionIdOrderByIdAsc(10L)).thenReturn(List.of(record));

		ReconciliationJobDetailResponse detail = service.getExecutionDetail(10L);

		assertThat(detail.summary().jobExecutionId()).isEqualTo(10L);
		assertThat(detail.summary().errorReportPath()).isNull();
		assertThat(detail.records()).hasSize(1);
		assertThat(detail.records().get(0).reference()).isEqualTo("REF-1");
	}

	@Test
	void shouldThrowJobExecutionNotFoundForDetailAndErrorReportWhenExecutionMissing() {
		when(jobRepository.getJobExecution(999L)).thenReturn(null);

		assertThatThrownBy(() -> service.getExecutionDetail(999L))
				.isInstanceOf(JobExecutionNotFoundException.class);
		assertThatThrownBy(() -> service.getErrorReportCsv(999L))
				.isInstanceOf(JobExecutionNotFoundException.class);
		verify(errorReportService, never()).readExecutionReport(999L);
	}

	@Test
	void shouldReturnErrorReportCsvWhenExecutionExists() {
		when(jobRepository.getJobExecution(3L)).thenReturn(sampleExecution(3L, DEFAULT_CSV));
		when(errorReportService.readExecutionReport(3L)).thenReturn("header\nrow1\n");

		String csv = service.getErrorReportCsv(3L);

		assertThat(csv).isEqualTo("header\nrow1\n");
	}

	private JobExecution sampleExecution(long id, String inputResource) {
		JobParameters params = new JobParametersBuilder()
				.addString(ReconciliationBatchConfig.PARAM_INPUT_RESOURCE, inputResource)
				.toJobParameters();
		JobExecution execution = new JobExecution(id, new JobInstance(id, "reconciliationJob"), params);
		execution.setStatus(BatchStatus.COMPLETED);
		execution.setStartTime(LocalDateTime.of(2026, 12, 18, 12, 0, 0));
		execution.setEndTime(LocalDateTime.of(2026, 12, 18, 12, 0, 1));

		StepExecution step = new StepExecution(id, "reconciliationChunkStep", execution);
		step.setReadCount(8L);
		step.setWriteCount(7L);
		step.setProcessSkipCount(1L);
		step.setCommitCount(2L);
		execution.addStepExecution(step);
		return execution;
	}

}
