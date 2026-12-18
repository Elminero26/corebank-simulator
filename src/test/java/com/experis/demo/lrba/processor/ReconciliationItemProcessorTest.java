package com.experis.demo.lrba.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.lrba.entity.ReconciliationStatus;
import com.experis.demo.lrba.exception.CorruptRecordException;
import com.experis.demo.lrba.model.ReconciliationCsvRow;
import com.experis.demo.lrba.model.ReconciliationItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReconciliationItemProcessorTest {

	@Mock
	private MovementRepository movementRepository;

	private ReconciliationItemProcessor processor;

	@BeforeEach
	void setUp() {
		processor = new ReconciliationItemProcessor(movementRepository);
	}

	@Test
	void shouldAcceptValidUniqueRow() {
		when(movementRepository.existsByReference("REF-001")).thenReturn(false);

		ReconciliationCsvRow row = new ReconciliationCsvRow(
				"REF-001",
				"ES9121000418450200051332",
				"CREDIT",
				"150.00",
				"EUR",
				"2026-12-18",
				"",
				"Abono lote",
				"BATCH_CSV"
		);

		ReconciliationItem item = processor.process(row);

		assertThat(item.isReadyToApply()).isTrue();
		assertThat(item.movementRequest().movementType()).isEqualTo(MovementType.CREDIT);
		assertThat(item.movementRequest().amount()).isEqualByComparingTo("150.00");
		assertThat(item.movementRequest().valueDate()).isEqualTo(item.movementRequest().operationDate());
	}

	@Test
	void shouldDetectDuplicateWithinSameCsvFile() {
		when(movementRepository.existsByReference("REF-DUP")).thenReturn(false);

		ReconciliationCsvRow row = new ReconciliationCsvRow(
				"REF-DUP",
				"ES9121000418450200051332",
				"DEBIT",
				"20.00",
				"EUR",
				"2026-12-18",
				"2026-12-18",
				"Cargo",
				"BATCH_CSV"
		);

		ReconciliationItem first = processor.process(row);
		ReconciliationItem second = processor.process(row);

		assertThat(first.isReadyToApply()).isTrue();
		assertThat(second.isReadyToApply()).isFalse();
		assertThat(second.preStatus()).isEqualTo(ReconciliationStatus.DUPLICATE);
		assertThat(second.reason()).contains("mismo fichero CSV");
	}

	@Test
	void shouldDetectDuplicateAlreadyPersistedInDatabase() {
		when(movementRepository.existsByReference("REF-DB-EXIST")).thenReturn(true);

		ReconciliationCsvRow row = new ReconciliationCsvRow(
				"REF-DB-EXIST",
				"ES9121000418450200051332",
				"CREDIT",
				"50.00",
				"EUR",
				"2026-12-18",
				"2026-12-18",
				"Ya existente",
				"BATCH_CSV"
		);

		ReconciliationItem item = processor.process(row);

		assertThat(item.isReadyToApply()).isFalse();
		assertThat(item.preStatus()).isEqualTo(ReconciliationStatus.DUPLICATE);
		assertThat(item.reason()).contains("BBDD");
	}

	@Test
	void shouldThrowCorruptRecordExceptionWhenReferenceOrFormatIsInvalid() {
		ReconciliationCsvRow missingRef = new ReconciliationCsvRow(
				" ",
				"ES9121000418450200051332",
				"DEBIT",
				"10.00",
				"EUR",
				"2026-12-18",
				"2026-12-18",
				"Sin ref",
				"BATCH_CSV"
		);
		assertThatThrownBy(() -> processor.process(missingRef))
				.isInstanceOf(CorruptRecordException.class)
				.hasMessageContaining("referencia");

		when(movementRepository.existsByReference("REF-BAD-AMT")).thenReturn(false);
		ReconciliationCsvRow invalidAmount = new ReconciliationCsvRow(
				"REF-BAD-AMT",
				"ES9121000418450200051332",
				"DEBIT",
				"NO_NUMERICO",
				"EUR",
				"2026-12-18",
				"2026-12-18",
				"Importe corrupto",
				"BATCH_CSV"
		);
		assertThatThrownBy(() -> processor.process(invalidAmount))
				.isInstanceOf(CorruptRecordException.class)
				.hasMessageContaining("Importe inválido");
	}

}
