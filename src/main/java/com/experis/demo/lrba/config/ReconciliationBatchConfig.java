package com.experis.demo.lrba.config;

import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.apx.service.BalanceCalculator;
import com.experis.demo.lrba.listener.ReconciliationJobListener;
import com.experis.demo.lrba.model.ReconciliationCsvRow;
import com.experis.demo.lrba.model.ReconciliationItem;
import com.experis.demo.lrba.processor.ReconciliationItemProcessor;
import com.experis.demo.lrba.repository.ReconciliationRecordRepository;
import com.experis.demo.lrba.service.ErrorReportService;
import com.experis.demo.lrba.skip.CorruptRecordSkipPolicy;
import com.experis.demo.lrba.skip.ReconciliationIncidentCollector;
import com.experis.demo.lrba.skip.ReconciliationSkipListener;
import com.experis.demo.lrba.writer.ReconciliationItemWriter;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class ReconciliationBatchConfig {

	public static final String RECONCILIATION_JOB_NAME = "reconciliationJob";
	public static final String RECONCILIATION_STEP_NAME = "reconciliationChunkStep";
	public static final String PARAM_INPUT_RESOURCE = "inputResource";

	@Value("${corebank.batch.reconciliation.chunk-size:5}")
	private int chunkSize;

	@Value("${corebank.batch.reconciliation.skip-limit:10}")
	private long skipLimit;

	@Value("${corebank.batch.reconciliation.default-input:classpath:batch/reconciliation-sample.csv}")
	private String defaultInputResource;

	@Bean
	public CorruptRecordSkipPolicy corruptRecordSkipPolicy() {
		return new CorruptRecordSkipPolicy(skipLimit);
	}

	@Bean
	@StepScope
	public ReconciliationIncidentCollector reconciliationIncidentCollector() {
		return new ReconciliationIncidentCollector();
	}

	@Bean
	@StepScope
	public ReconciliationSkipListener reconciliationSkipListener(
			@Value("#{stepExecution.jobExecutionId}") Long jobExecutionId,
			ReconciliationIncidentCollector incidentCollector,
			ReconciliationRecordRepository reconciliationRecordRepository,
			ErrorReportService errorReportService
	) {
		return new ReconciliationSkipListener(
				jobExecutionId,
				incidentCollector,
				reconciliationRecordRepository,
				errorReportService
		);
	}

	@Bean
	@StepScope
	public FlatFileItemReader<ReconciliationCsvRow> reconciliationCsvReader(
			@Value("#{jobParameters['inputResource']}") String inputResource,
			ResourceLoader resourceLoader
	) {
		String location = (inputResource != null && !inputResource.isBlank())
				? inputResource
				: defaultInputResource;
		Resource resource = resourceLoader.getResource(location);

		return new FlatFileItemReaderBuilder<ReconciliationCsvRow>()
				.name("reconciliationCsvReader")
				.resource(resource)
				.encoding("UTF-8")
				.linesToSkip(1)
				.delimited()
				.delimiter(",")
				.names(
						"reference",
						"accountNumber",
						"movementType",
						"amount",
						"currency",
						"operationDate",
						"valueDate",
						"concept",
						"channel"
				)
				.fieldSetMapper(fieldSet -> new ReconciliationCsvRow(
						fieldSet.readString("reference"),
						fieldSet.readString("accountNumber"),
						fieldSet.readString("movementType"),
						fieldSet.readString("amount"),
						fieldSet.readString("currency"),
						fieldSet.readString("operationDate"),
						fieldSet.readString("valueDate"),
						fieldSet.readString("concept"),
						fieldSet.readString("channel")
				))
				.build();
	}

	@Bean
	@StepScope
	public ReconciliationItemProcessor reconciliationItemProcessor(MovementRepository movementRepository) {
		return new ReconciliationItemProcessor(movementRepository);
	}

	@Bean
	@StepScope
	public ReconciliationItemWriter reconciliationItemWriter(
			@Value("#{stepExecution.jobExecutionId}") Long jobExecutionId,
			AccountRepository accountRepository,
			MovementRepository movementRepository,
			ReconciliationRecordRepository reconciliationRecordRepository,
			BalanceCalculator balanceCalculator,
			ReconciliationIncidentCollector incidentCollector
	) {
		return new ReconciliationItemWriter(
				jobExecutionId,
				accountRepository,
				movementRepository,
				reconciliationRecordRepository,
				balanceCalculator,
				incidentCollector
		);
	}

	@Bean
	public Step reconciliationStep(
			JobRepository jobRepository,
			PlatformTransactionManager transactionManager,
			FlatFileItemReader<ReconciliationCsvRow> reconciliationCsvReader,
			ReconciliationItemProcessor reconciliationItemProcessor,
			ReconciliationItemWriter reconciliationItemWriter,
			CorruptRecordSkipPolicy corruptRecordSkipPolicy,
			ReconciliationSkipListener reconciliationSkipListener
	) {
		return new StepBuilder(RECONCILIATION_STEP_NAME, jobRepository)
				.<ReconciliationCsvRow, ReconciliationItem>chunk(chunkSize)
				.transactionManager(transactionManager)
				.reader(reconciliationCsvReader)
				.processor(reconciliationItemProcessor)
				.writer(reconciliationItemWriter)
				.faultTolerant()
				.skipPolicy(corruptRecordSkipPolicy)
				.skipListener(reconciliationSkipListener)
				.listener((StepExecutionListener) reconciliationSkipListener)
				.build();
	}

	@Bean
	public Job reconciliationJob(
			JobRepository jobRepository,
			Step reconciliationStep,
			ReconciliationJobListener reconciliationJobListener
	) {
		return new JobBuilder(RECONCILIATION_JOB_NAME, jobRepository)
				.listener(reconciliationJobListener)
				.start(reconciliationStep)
				.build();
	}

}
