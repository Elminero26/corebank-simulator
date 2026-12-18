package com.experis.demo.lrba.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.lrba.entity.ReconciliationStatus;
import com.experis.demo.lrba.exception.CorruptRecordException;
import com.experis.demo.lrba.model.ReconciliationCsvRow;
import com.experis.demo.lrba.model.ReconciliationItem;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReconciliationItemProcessor - Pruebas unitarias de casos límite y excepciones")
class ReconciliationItemProcessorTest {

	@Mock
	private MovementRepository movementRepository;

	private ReconciliationItemProcessor processor;

	@BeforeEach
	void setUp() {
		processor = new ReconciliationItemProcessor(movementRepository);
	}

	@Nested
	@DisplayName("Filas válidas y límites exactos permitidos")
	class ValidRowsTests {

		@Test
		void shouldTrimFieldsAndDefaultEmptyValueDateToOperationDate() {
			when(movementRepository.existsByReference("REF-001")).thenReturn(false);

			ReconciliationCsvRow row = new ReconciliationCsvRow(
					"  REF-001  ",
					" ES9121000418450200051332 ",
					" CREDIT ",
					" 150.00 ",
					" EUR ",
					" 2026-12-18 ",
					"   ",
					"  Abono lote  ",
					" BATCH_CSV "
			);

			ReconciliationItem item = processor.process(row);

			assertThat(item.isReadyToApply()).isTrue();
			assertThat(item.movementRequest().reference()).isEqualTo("REF-001");
			assertThat(item.movementRequest().accountNumber()).isEqualTo("ES9121000418450200051332");
			assertThat(item.movementRequest().movementType()).isEqualTo(MovementType.CREDIT);
			assertThat(item.movementRequest().amount()).isEqualByComparingTo("150.00");
			assertThat(item.movementRequest().currency()).isEqualTo("EUR");
			assertThat(item.movementRequest().operationDate()).isEqualTo(LocalDate.of(2026, 12, 18));
			assertThat(item.movementRequest().valueDate()).isEqualTo(LocalDate.of(2026, 12, 18));
			assertThat(item.movementRequest().concept()).isEqualTo("Abono lote");
			assertThat(item.movementRequest().channel()).isEqualTo("BATCH_CSV");
		}

		@Test
		void shouldAcceptExactBoundaryLengthsAndMinimumAmount() {
			when(movementRepository.existsByReference("REF-BOUNDARY")).thenReturn(false);

			String exact10CharAccount = "ES12345678";
			String exact140Concept = "A".repeat(140);
			String exact30Channel = "C".repeat(30);

			ReconciliationCsvRow row = new ReconciliationCsvRow(
					"REF-BOUNDARY",
					exact10CharAccount,
					"DEBIT",
					"0.01",
					"USD",
					"2026-12-18",
					"2026-12-20",
					exact140Concept,
					exact30Channel
			);

			ReconciliationItem item = processor.process(row);

			assertThat(item.isReadyToApply()).isTrue();
			assertThat(item.movementRequest().amount()).isEqualByComparingTo("0.01");
			assertThat(item.movementRequest().valueDate()).isEqualTo(LocalDate.of(2026, 12, 20));
		}

		@Test
		void shouldAcceptMaximum34CharAccountNumber() {
			when(movementRepository.existsByReference("REF-MAX-ACC")).thenReturn(false);

			ReconciliationCsvRow row = validRow("REF-MAX-ACC", "A".repeat(34), "CREDIT", "10.50", "EUR",
					"2026-12-18", "2026-12-18", "Concepto", "WEB");

			ReconciliationItem item = processor.process(row);

			assertThat(item.isReadyToApply()).isTrue();
		}

	}

	@Nested
	@DisplayName("Detección de duplicados (intra-CSV y BBDD)")
	class DuplicateDetectionTests {

		@Test
		void shouldDetectDuplicateWithinSameCsvWithoutQueryingDatabaseTwice() {
			when(movementRepository.existsByReference("REF-DUP")).thenReturn(false);

			ReconciliationCsvRow firstRow = validRow("REF-DUP", "ES9121000418450200051332", "DEBIT", "20.00", "EUR",
					"2026-12-18", "2026-12-18", "Cargo", "BATCH_CSV");
			ReconciliationCsvRow secondRowWithSpaces = validRow(" REF-DUP ", "ES9121000418450200051332", "DEBIT", "20.00", "EUR",
					"2026-12-18", "2026-12-18", "Cargo duplicado", "BATCH_CSV");

			ReconciliationItem first = processor.process(firstRow);
			ReconciliationItem second = processor.process(secondRowWithSpaces);

			assertThat(first.isReadyToApply()).isTrue();
			assertThat(second.isReadyToApply()).isFalse();
			assertThat(second.preStatus()).isEqualTo(ReconciliationStatus.DUPLICATE);
			assertThat(second.reason()).contains("mismo fichero CSV");
			verify(movementRepository, times(1)).existsByReference("REF-DUP");
		}

		@Test
		void shouldDetectDuplicateAlreadyPersistedInDatabase() {
			when(movementRepository.existsByReference("REF-DB-EXIST")).thenReturn(true);

			ReconciliationCsvRow row = validRow("REF-DB-EXIST", "ES9121000418450200051332", "CREDIT", "50.00", "EUR",
					"2026-12-18", "2026-12-18", "Ya existente", "BATCH_CSV");

			ReconciliationItem item = processor.process(row);

			assertThat(item.isReadyToApply()).isFalse();
			assertThat(item.preStatus()).isEqualTo(ReconciliationStatus.DUPLICATE);
			assertThat(item.reason()).contains("BBDD");
		}

	}

	@Nested
	@DisplayName("Registros corruptos (CorruptRecordException)")
	class CorruptRecordsTests {

		@ParameterizedTest(name = "Referencia inválida: ''{0}''")
		@NullAndEmptySource
		@ValueSource(strings = { "   " })
		void shouldThrowWhenReferenceIsBlank(String reference) {
			ReconciliationCsvRow row = validRow(reference, "ES9121000418450200051332", "DEBIT", "10.00", "EUR",
					"2026-12-18", "2026-12-18", "Concepto", "BATCH_CSV");

			assertThatThrownBy(() -> processor.process(row))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("referencia");
		}

		@ParameterizedTest(name = "Cuenta inválida: ''{0}''")
		@NullAndEmptySource
		@ValueSource(strings = { "123456789", "es9121000418450200051332", "ES91-2100-0418", "A1234567890123456789012345678901234" })
		void shouldThrowWhenAccountNumberIsInvalid(String accountNumber) {
			when(movementRepository.existsByReference("REF-ACC")).thenReturn(false);

			ReconciliationCsvRow row = validRow("REF-ACC", accountNumber, "DEBIT", "10.00", "EUR",
					"2026-12-18", "2026-12-18", "Concepto", "BATCH_CSV");

			assertThatThrownBy(() -> processor.process(row))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("cuenta");
		}

		@ParameterizedTest(name = "Tipo de movimiento inválido: ''{0}''")
		@NullAndEmptySource
		@ValueSource(strings = { "TRANSFER", "debit", "CARGO" })
		void shouldThrowWhenMovementTypeIsInvalid(String movementType) {
			when(movementRepository.existsByReference("REF-TYPE")).thenReturn(false);

			ReconciliationCsvRow row = validRow("REF-TYPE", "ES9121000418450200051332", movementType, "10.00", "EUR",
					"2026-12-18", "2026-12-18", "Concepto", "BATCH_CSV");

			assertThatThrownBy(() -> processor.process(row))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Tipo de movimiento");
		}

		@ParameterizedTest(name = "Importe inválido: ''{0}''")
		@NullAndEmptySource
		@ValueSource(strings = { "NO_NUMERICO", "0.00", "-0.01", "-100.00", "10.123" })
		void shouldThrowWhenAmountIsInvalid(String amount) {
			when(movementRepository.existsByReference("REF-AMT")).thenReturn(false);

			ReconciliationCsvRow row = validRow("REF-AMT", "ES9121000418450200051332", "DEBIT", amount, "EUR",
					"2026-12-18", "2026-12-18", "Concepto", "BATCH_CSV");

			assertThatThrownBy(() -> processor.process(row))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Importe inválido");
		}

		@ParameterizedTest(name = "Divisa inválida: ''{0}''")
		@NullAndEmptySource
		@ValueSource(strings = { "EU", "EURO", "eur", "123" })
		void shouldThrowWhenCurrencyIsInvalid(String currency) {
			when(movementRepository.existsByReference("REF-CUR")).thenReturn(false);

			ReconciliationCsvRow row = validRow("REF-CUR", "ES9121000418450200051332", "DEBIT", "10.00", currency,
					"2026-12-18", "2026-12-18", "Concepto", "BATCH_CSV");

			assertThatThrownBy(() -> processor.process(row))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Divisa inválida");
		}

		@ParameterizedTest(name = "Fecha de operación inválida: ''{0}''")
		@NullAndEmptySource
		@ValueSource(strings = { "18-12-2026", "2026/12/18", "2026-13-01", "fecha-mala" })
		void shouldThrowWhenOperationDateIsInvalid(String operationDate) {
			when(movementRepository.existsByReference("REF-OPDATE")).thenReturn(false);

			ReconciliationCsvRow row = validRow("REF-OPDATE", "ES9121000418450200051332", "DEBIT", "10.00", "EUR",
					operationDate, "2026-12-18", "Concepto", "BATCH_CSV");

			assertThatThrownBy(() -> processor.process(row))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Fecha de operación");
		}

		@ParameterizedTest(name = "Fecha valor inválida: ''{0}''")
		@ValueSource(strings = { "18-12-2026", "fecha-invalida" })
		void shouldThrowWhenValueDateIsInvalid(String valueDate) {
			when(movementRepository.existsByReference("REF-VALDATE")).thenReturn(false);

			ReconciliationCsvRow row = validRow("REF-VALDATE", "ES9121000418450200051332", "DEBIT", "10.00", "EUR",
					"2026-12-18", valueDate, "Concepto", "BATCH_CSV");

			assertThatThrownBy(() -> processor.process(row))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Fecha valor");
		}

		@Test
		void shouldThrowWhenConceptIsBlankOrExceeds140Chars() {
			when(movementRepository.existsByReference("REF-C1")).thenReturn(false);
			when(movementRepository.existsByReference("REF-C2")).thenReturn(false);

			ReconciliationCsvRow blankConcept = validRow("REF-C1", "ES9121000418450200051332", "DEBIT", "10.00", "EUR",
					"2026-12-18", "2026-12-18", "   ", "BATCH_CSV");
			ReconciliationCsvRow longConcept = validRow("REF-C2", "ES9121000418450200051332", "DEBIT", "10.00", "EUR",
					"2026-12-18", "2026-12-18", "X".repeat(141), "BATCH_CSV");

			assertThatThrownBy(() -> processor.process(blankConcept))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Concepto");
			assertThatThrownBy(() -> processor.process(longConcept))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Concepto");
		}

		@Test
		void shouldThrowWhenChannelIsBlankOrExceeds30Chars() {
			when(movementRepository.existsByReference("REF-CH1")).thenReturn(false);
			when(movementRepository.existsByReference("REF-CH2")).thenReturn(false);

			ReconciliationCsvRow blankChannel = validRow("REF-CH1", "ES9121000418450200051332", "DEBIT", "10.00", "EUR",
					"2026-12-18", "2026-12-18", "Concepto", "");
			ReconciliationCsvRow longChannel = validRow("REF-CH2", "ES9121000418450200051332", "DEBIT", "10.00", "EUR",
					"2026-12-18", "2026-12-18", "Concepto", "Y".repeat(31));

			assertThatThrownBy(() -> processor.process(blankChannel))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Canal");
			assertThatThrownBy(() -> processor.process(longChannel))
					.isInstanceOf(CorruptRecordException.class)
					.hasMessageContaining("Canal");
		}

	}

	private ReconciliationCsvRow validRow(
			String reference,
			String accountNumber,
			String movementType,
			String amount,
			String currency,
			String operationDate,
			String valueDate,
			String concept,
			String channel
	) {
		return new ReconciliationCsvRow(
				reference,
				accountNumber,
				movementType,
				amount,
				currency,
				operationDate,
				valueDate,
				concept,
				channel
		);
	}

}
