package com.experis.demo.lrba.writer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.apx.service.BalanceCalculator;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementType;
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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.infrastructure.item.Chunk;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReconciliationItemWriter - Pruebas unitarias de escritura por chunks")
class ReconciliationItemWriterTest {

	@Mock
	private AccountRepository accountRepository;

	@Mock
	private MovementRepository movementRepository;

	@Mock
	private ReconciliationRecordRepository reconciliationRecordRepository;

	private ReconciliationIncidentCollector incidentCollector;
	private ReconciliationItemWriter writer;

	@BeforeEach
	void setUp() {
		incidentCollector = new ReconciliationIncidentCollector();
		writer = new ReconciliationItemWriter(
				42L,
				accountRepository,
				movementRepository,
				reconciliationRecordRepository,
				new BalanceCalculator(),
				incidentCollector
		);
	}

	@Test
	@SuppressWarnings("unchecked")
	void shouldHandleMixedChunkWithConciledDuplicatesAndBusinessRejections() {
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		AccountEntity activeEur = new AccountEntity(
				"ES9121000418450200051332", "Principal", "EUR", new BigDecimal("100.00"), AccountStatus.ACTIVE, now);
		AccountEntity blockedEur = new AccountEntity(
				"ES1021000418450200099999", "Bloqueada", "EUR", new BigDecimal("500.00"), AccountStatus.BLOCKED, now);

		when(movementRepository.existsByReference("REF-OK")).thenReturn(false);
		when(movementRepository.existsByReference("REF-LATE-DUP")).thenReturn(true);
		when(movementRepository.existsByReference("REF-NO-ACC")).thenReturn(false);
		when(movementRepository.existsByReference("REF-BLOCKED")).thenReturn(false);
		when(movementRepository.existsByReference("REF-CUR")).thenReturn(false);
		when(movementRepository.existsByReference("REF-NO-FUNDS")).thenReturn(false);

		when(accountRepository.findByAccountNumberForUpdate("ES9121000418450200051332")).thenReturn(Optional.of(activeEur));
		when(accountRepository.findByAccountNumberForUpdate("ES0000000000000000000000")).thenReturn(Optional.empty());
		when(accountRepository.findByAccountNumberForUpdate("ES1021000418450200099999")).thenReturn(Optional.of(blockedEur));
		when(accountRepository.save(any(AccountEntity.class))).thenAnswer(inv -> inv.getArgument(0));
		when(movementRepository.save(any(MovementEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		Chunk<ReconciliationItem> chunk = Chunk.of(
				readyItem("REF-OK", "ES9121000418450200051332", MovementType.DEBIT, "40.00", "EUR"),
				ReconciliationItem.duplicate(row("REF-PRE-DUP", "ES9121000418450200051332", "DEBIT", "10.00", "EUR"),
						new BigDecimal("10.00"), "Duplicado intra-CSV"),
				readyItem("REF-LATE-DUP", "ES9121000418450200051332", MovementType.CREDIT, "10.00", "EUR"),
				readyItem("REF-NO-ACC", "ES0000000000000000000000", MovementType.CREDIT, "20.00", "EUR"),
				readyItem("REF-BLOCKED", "ES1021000418450200099999", MovementType.CREDIT, "20.00", "EUR"),
				readyItem("REF-CUR", "ES9121000418450200051332", MovementType.CREDIT, "20.00", "USD"),
				readyItem("REF-NO-FUNDS", "ES9121000418450200051332", MovementType.DEBIT, "70.00", "EUR")
		);

		writer.write(chunk);

		// Saldo actualizado tras REF-OK (100 - 40 = 60); REF-NO-FUNDS (70 > 60) fue rechazado
		assertThat(activeEur.getBalance()).isEqualByComparingTo("60.00");

		ArgumentCaptor<List<ReconciliationRecordEntity>> captor = ArgumentCaptor.forClass(List.class);
		verify(reconciliationRecordRepository).saveAll(captor.capture());
		List<ReconciliationRecordEntity> savedAudit = captor.getValue();

		assertThat(savedAudit).hasSize(7);
		assertThat(savedAudit).extracting(ReconciliationRecordEntity::getStatus).containsExactly(
				ReconciliationStatus.CONCILED,
				ReconciliationStatus.DUPLICATE,
				ReconciliationStatus.DUPLICATE,
				ReconciliationStatus.REJECTED,
				ReconciliationStatus.REJECTED,
				ReconciliationStatus.REJECTED,
				ReconciliationStatus.REJECTED
		);
		assertThat(savedAudit.get(0).getMovementId()).startsWith("MOV-");
		assertThat(savedAudit.get(0).getJobExecutionId()).isEqualTo(42L);

		// Las 4 incidencias de negocio deben quedar en el collector para error_report.csv
		assertThat(incidentCollector.getEntries())
				.hasSize(4)
				.extracting(ErrorReportEntry::errorType)
				.containsExactly(
						"APX_ACCOUNT_NOT_FOUND",
						"APX_ACCOUNT_INACTIVE",
						"APX_CURRENCY_MISMATCH",
						"APX_INSUFFICIENT_FUNDS"
				);
	}

	private ReconciliationItem readyItem(String ref, String acc, MovementType type, String amt, String cur) {
		ReconciliationCsvRow csvRow = row(ref, acc, type.name(), amt, cur);
		CreateMovementRequest req = new CreateMovementRequest(
				acc, type, new BigDecimal(amt), cur,
				LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 18),
				"Concepto test", "BATCH_CSV", ref
		);
		return ReconciliationItem.readyToApply(csvRow, req);
	}

	private ReconciliationCsvRow row(String ref, String acc, String type, String amt, String cur) {
		return new ReconciliationCsvRow(ref, acc, type, amt, cur, "2026-12-18", "2026-12-18", "Concepto test", "BATCH_CSV");
	}

}
