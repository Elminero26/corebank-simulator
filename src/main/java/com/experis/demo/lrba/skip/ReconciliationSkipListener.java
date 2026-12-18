package com.experis.demo.lrba.skip;

import com.experis.demo.lrba.entity.ReconciliationRecordEntity;
import com.experis.demo.lrba.entity.ReconciliationStatus;
import com.experis.demo.lrba.model.ErrorReportEntry;
import com.experis.demo.lrba.model.ReconciliationCsvRow;
import com.experis.demo.lrba.model.ReconciliationItem;
import com.experis.demo.lrba.repository.ReconciliationRecordRepository;
import com.experis.demo.lrba.service.ErrorReportService;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;

public class ReconciliationSkipListener
		implements SkipListener<ReconciliationCsvRow, ReconciliationItem>, StepExecutionListener {

	private static final Logger log = LoggerFactory.getLogger(ReconciliationSkipListener.class);

	private final Long jobExecutionId;
	private final ReconciliationIncidentCollector incidentCollector;
	private final ReconciliationRecordRepository reconciliationRecordRepository;
	private final ErrorReportService errorReportService;

	public ReconciliationSkipListener(
			Long jobExecutionId,
			ReconciliationIncidentCollector incidentCollector,
			ReconciliationRecordRepository reconciliationRecordRepository,
			ErrorReportService errorReportService
	) {
		this.jobExecutionId = jobExecutionId;
		this.incidentCollector = incidentCollector;
		this.reconciliationRecordRepository = reconciliationRecordRepository;
		this.errorReportService = errorReportService;
	}

	@Override
	public void onSkipInRead(Throwable t) {
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		FlatFileParseException parseEx = findFlatFileParseException(t);

		Integer lineNumber = parseEx != null ? parseEx.getLineNumber() : null;
		String rawInput = parseEx != null ? parseEx.getInput() : "";
		String reason = parseEx != null
				? "Línea CSV corrupta en lectura (línea " + parseEx.getLineNumber() + "): " + conciseMessage(parseEx)
				: "Error de lectura en registro CSV: " + conciseMessage(t);

		log.warn("LRBA SKIP_READ jobExecutionId={} line={} rawInput='{}' reason={}",
				jobExecutionId, lineNumber, rawInput, reason);

		incidentCollector.add(new ErrorReportEntry(
				jobExecutionId,
				"SKIP_READ",
				lineNumber,
				null,
				null,
				rawInput,
				t.getClass().getSimpleName(),
				reason,
				now
		));

		reconciliationRecordRepository.save(new ReconciliationRecordEntity(
				jobExecutionId,
				lineNumber != null ? "LINE-" + lineNumber : "CORRUPT",
				null,
				null,
				null,
				null,
				ReconciliationStatus.REJECTED,
				null,
				truncate("[SKIP_READ] " + reason, 255),
				now
		));
	}

	@Override
	public void onSkipInProcess(ReconciliationCsvRow item, Throwable t) {
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		String rawInput = formatRawRow(item);
		String reason = conciseMessage(t);

		log.warn("LRBA SKIP_PROCESS jobExecutionId={} reference={} account={} reason={}",
				jobExecutionId, item.reference(), item.accountNumber(), reason);

		incidentCollector.add(new ErrorReportEntry(
				jobExecutionId,
				"SKIP_PROCESS",
				null,
				item.reference(),
				item.accountNumber(),
				rawInput,
				t.getClass().getSimpleName(),
				reason,
				now
		));

		reconciliationRecordRepository.save(new ReconciliationRecordEntity(
				jobExecutionId,
				truncate(item.reference(), 64),
				truncate(item.accountNumber(), 34),
				truncate(item.movementType(), 16),
				null,
				truncate(item.currency(), 8),
				ReconciliationStatus.REJECTED,
				null,
				truncate("[SKIP_PROCESS] " + reason, 255),
				now
		));
	}

	@Override
	public ExitStatus afterStep(StepExecution stepExecution) {
		errorReportService.writeReport(jobExecutionId, incidentCollector.getEntries());
		return stepExecution.getExitStatus();
	}

	private FlatFileParseException findFlatFileParseException(Throwable throwable) {
		Throwable current = throwable;
		while (current != null) {
			if (current instanceof FlatFileParseException parseEx) {
				return parseEx;
			}
			current = current.getCause();
		}
		return null;
	}

	private String formatRawRow(ReconciliationCsvRow row) {
		return String.join(",",
				safe(row.reference()),
				safe(row.accountNumber()),
				safe(row.movementType()),
				safe(row.amount()),
				safe(row.currency()),
				safe(row.operationDate()),
				safe(row.valueDate()),
				safe(row.concept()),
				safe(row.channel())
		);
	}

	private String safe(String value) {
		return Objects.toString(value, "");
	}

	private String conciseMessage(Throwable t) {
		if (t.getCause() != null && t.getCause().getMessage() != null && !t.getCause().getMessage().isBlank()) {
			return t.getCause().getMessage();
		}
		return t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
	}

	private String truncate(String value, int maxLength) {
		if (value == null || value.length() <= maxLength) {
			return value;
		}
		return value.substring(0, maxLength);
	}

}
