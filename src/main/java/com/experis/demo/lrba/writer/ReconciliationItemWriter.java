package com.experis.demo.lrba.writer;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.apx.exception.InsufficientFundsException;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.apx.service.BalanceCalculator;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.lrba.entity.ReconciliationRecordEntity;
import com.experis.demo.lrba.entity.ReconciliationStatus;
import com.experis.demo.lrba.model.ErrorReportEntry;
import com.experis.demo.lrba.model.ReconciliationCsvRow;
import com.experis.demo.lrba.model.ReconciliationItem;
import com.experis.demo.lrba.repository.ReconciliationRecordRepository;
import com.experis.demo.lrba.skip.ReconciliationIncidentCollector;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

public class ReconciliationItemWriter implements ItemWriter<ReconciliationItem> {

	private static final Logger log = LoggerFactory.getLogger(ReconciliationItemWriter.class);

	private final Long jobExecutionId;
	private final AccountRepository accountRepository;
	private final MovementRepository movementRepository;
	private final ReconciliationRecordRepository reconciliationRecordRepository;
	private final BalanceCalculator balanceCalculator;
	private final ReconciliationIncidentCollector incidentCollector;

	public ReconciliationItemWriter(
			Long jobExecutionId,
			AccountRepository accountRepository,
			MovementRepository movementRepository,
			ReconciliationRecordRepository reconciliationRecordRepository,
			BalanceCalculator balanceCalculator,
			ReconciliationIncidentCollector incidentCollector
	) {
		this.jobExecutionId = jobExecutionId;
		this.accountRepository = accountRepository;
		this.movementRepository = movementRepository;
		this.reconciliationRecordRepository = reconciliationRecordRepository;
		this.balanceCalculator = balanceCalculator;
		this.incidentCollector = incidentCollector;
	}

	@Override
	public void write(Chunk<? extends ReconciliationItem> chunk) {
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		List<ReconciliationRecordEntity> auditRecords = new ArrayList<>(chunk.size());

		for (ReconciliationItem item : chunk) {
			if (!item.isReadyToApply()) {
				auditRecords.add(buildAuditRecord(item, item.preStatus(), null, item.reason(), now));
				continue;
			}
			auditRecords.add(processAccountingItem(item, now));
		}

		reconciliationRecordRepository.saveAll(auditRecords);
		log.debug("jobExecutionId={} chunk persisted size={}", jobExecutionId, auditRecords.size());
	}

	private ReconciliationRecordEntity processAccountingItem(ReconciliationItem item, OffsetDateTime now) {
		CreateMovementRequest request = item.movementRequest();

		if (movementRepository.existsByReference(request.reference())) {
			return buildAuditRecord(
					item,
					ReconciliationStatus.DUPLICATE,
					null,
					"Referencia ya contabilizada previamente en BBDD",
					now
			);
		}

		Optional<AccountEntity> accountOpt = accountRepository.findByAccountNumberForUpdate(request.accountNumber());
		if (accountOpt.isEmpty()) {
			String reason = "No se encontró la cuenta bancaria: " + request.accountNumber();
			recordBusinessIncident(item, "APX_ACCOUNT_NOT_FOUND", reason, now);
			return buildAuditRecord(item, ReconciliationStatus.REJECTED, null, reason, now);
		}

		AccountEntity account = accountOpt.get();
		if (account.getStatus() != AccountStatus.ACTIVE) {
			String reason = "La cuenta " + account.getAccountNumber()
					+ " no permite operaciones porque su estado es " + account.getStatus();
			recordBusinessIncident(item, "APX_ACCOUNT_INACTIVE", reason, now);
			return buildAuditRecord(item, ReconciliationStatus.REJECTED, null, reason, now);
		}

		if (!account.getCurrency().equals(request.currency())) {
			String reason = "La divisa del movimiento (" + request.currency()
					+ ") no coincide con la divisa de la cuenta (" + account.getCurrency() + ")";
			recordBusinessIncident(item, "APX_CURRENCY_MISMATCH", reason, now);
			return buildAuditRecord(item, ReconciliationStatus.REJECTED, null, reason, now);
		}

		BigDecimal newBalance;
		try {
			newBalance = balanceCalculator.calculateNewBalance(account, request.movementType(), request.amount());
		}
		catch (InsufficientFundsException ex) {
			recordBusinessIncident(item, "APX_INSUFFICIENT_FUNDS", ex.getMessage(), now);
			return buildAuditRecord(item, ReconciliationStatus.REJECTED, null, ex.getMessage(), now);
		}

		account.updateBalance(newBalance, now);
		accountRepository.save(account);

		LocalDate effectiveValueDate = request.valueDate() != null ? request.valueDate() : request.operationDate();
		MovementEntity movement = new MovementEntity(
				"MOV-" + UUID.randomUUID(),
				account,
				request.movementType(),
				request.amount(),
				newBalance,
				request.currency(),
				request.operationDate(),
				effectiveValueDate,
				request.concept(),
				request.channel(),
				request.reference(),
				MovementStatus.POSTED,
				now
		);
		MovementEntity saved = movementRepository.save(movement);

		return buildAuditRecord(
				item,
				ReconciliationStatus.CONCILED,
				saved.getMovementId(),
				"Movimiento conciliado y contabilizado (saldo resultante: " + newBalance + " " + request.currency() + ")",
				now
		);
	}

	private void recordBusinessIncident(
			ReconciliationItem item,
			String errorType,
			String reason,
			OffsetDateTime timestamp
	) {
		ReconciliationCsvRow row = item.row();
		incidentCollector.add(new ErrorReportEntry(
				jobExecutionId,
				"BUSINESS_REJECTED",
				null,
				row.reference(),
				row.accountNumber(),
				formatRawRow(row),
				errorType,
				reason,
				timestamp
		));
	}

	private ReconciliationRecordEntity buildAuditRecord(
			ReconciliationItem item,
			ReconciliationStatus status,
			String movementId,
			String reason,
			OffsetDateTime timestamp
	) {
		ReconciliationCsvRow row = item.row();
		return new ReconciliationRecordEntity(
				jobExecutionId,
				truncate(row.reference(), 64),
				truncate(row.accountNumber(), 34),
				truncate(row.movementType(), 16),
				item.parsedAmount(),
				truncate(row.currency(), 8),
				status,
				movementId,
				truncate(reason, 255),
				timestamp
		);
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

	private String truncate(String value, int maxLength) {
		if (value == null || value.length() <= maxLength) {
			return value;
		}
		return value.substring(0, maxLength);
	}

}
