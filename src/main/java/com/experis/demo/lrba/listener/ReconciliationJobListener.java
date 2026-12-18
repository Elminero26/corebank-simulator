package com.experis.demo.lrba.listener;

import com.experis.demo.lrba.entity.ReconciliationStatus;
import com.experis.demo.lrba.repository.ReconciliationRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.stereotype.Component;

@Component
public class ReconciliationJobListener implements JobExecutionListener {

	private static final Logger log = LoggerFactory.getLogger(ReconciliationJobListener.class);

	private final ReconciliationRecordRepository reconciliationRecordRepository;

	public ReconciliationJobListener(ReconciliationRecordRepository reconciliationRecordRepository) {
		this.reconciliationRecordRepository = reconciliationRecordRepository;
	}

	@Override
	public void beforeJob(JobExecution jobExecution) {
		log.info("LRBA Batch iniciado: jobName={} jobExecutionId={} params={}",
				jobExecution.getJobInstance().getJobName(),
				jobExecution.getId(),
				jobExecution.getJobParameters());
	}

	@Override
	public void afterJob(JobExecution jobExecution) {
		Long executionId = jobExecution.getId();
		long conciled = reconciliationRecordRepository.countByJobExecutionIdAndStatus(executionId, ReconciliationStatus.CONCILED);
		long duplicates = reconciliationRecordRepository.countByJobExecutionIdAndStatus(executionId, ReconciliationStatus.DUPLICATE);
		long rejected = reconciliationRecordRepository.countByJobExecutionIdAndStatus(executionId, ReconciliationStatus.REJECTED);

		long readCount = jobExecution.getStepExecutions().stream().mapToLong(StepExecution::getReadCount).sum();
		long commitCount = jobExecution.getStepExecutions().stream().mapToLong(StepExecution::getCommitCount).sum();
		long skipCount = jobExecution.getStepExecutions().stream().mapToLong(StepExecution::getSkipCount).sum();

		log.info("LRBA Batch finalizado: jobExecutionId={} status={} read={} skips={} commits={} conciled={} duplicates={} rejected={}",
				executionId,
				jobExecution.getStatus(),
				readCount,
				skipCount,
				commitCount,
				conciled,
				duplicates,
				rejected);
	}

}
