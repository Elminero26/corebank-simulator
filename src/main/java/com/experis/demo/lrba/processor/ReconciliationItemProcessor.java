package com.experis.demo.lrba.processor;

import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.lrba.model.ReconciliationCsvRow;
import com.experis.demo.lrba.model.ReconciliationItem;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.batch.infrastructure.item.ItemProcessor;

public class ReconciliationItemProcessor implements ItemProcessor<ReconciliationCsvRow, ReconciliationItem> {

	private static final Pattern ACCOUNT_PATTERN = Pattern.compile("^[A-Z0-9]{10,34}$");
	private static final Pattern CURRENCY_PATTERN = Pattern.compile("^[A-Z]{3}$");
	private static final BigDecimal MIN_AMOUNT = new BigDecimal("0.01");

	private final MovementRepository movementRepository;
	private final Set<String> seenReferencesInFile = new HashSet<>();

	public ReconciliationItemProcessor(MovementRepository movementRepository) {
		this.movementRepository = movementRepository;
	}

	@Override
	public ReconciliationItem process(ReconciliationCsvRow rawRow) {
		ReconciliationCsvRow row = trimRow(rawRow);

		BigDecimal parsedAmount = tryParseAmount(row.amount());

		if (isBlank(row.reference())) {
			return ReconciliationItem.rejected(row, parsedAmount, "La referencia es obligatoria para conciliación Batch");
		}
		if (!seenReferencesInFile.add(row.reference())) {
			return ReconciliationItem.duplicate(row, parsedAmount, "Referencia duplicada dentro del mismo fichero CSV");
		}
		if (movementRepository.existsByReference(row.reference())) {
			return ReconciliationItem.duplicate(row, parsedAmount, "Referencia ya contabilizada previamente en BBDD");
		}

		if (isBlank(row.accountNumber()) || !ACCOUNT_PATTERN.matcher(row.accountNumber()).matches()) {
			return ReconciliationItem.rejected(row, parsedAmount, "Número de cuenta inválido o ausente");
		}

		MovementType movementType;
		try {
			movementType = MovementType.valueOf(row.movementType());
		}
		catch (IllegalArgumentException | NullPointerException ex) {
			return ReconciliationItem.rejected(row, parsedAmount, "Tipo de movimiento inválido (permitidos: DEBIT, CREDIT)");
		}

		if (parsedAmount == null || parsedAmount.compareTo(MIN_AMOUNT) < 0 || parsedAmount.scale() > 2) {
			return ReconciliationItem.rejected(row, parsedAmount, "Importe inválido (debe ser >= 0.01 y máximo 2 decimales)");
		}

		if (isBlank(row.currency()) || !CURRENCY_PATTERN.matcher(row.currency()).matches()) {
			return ReconciliationItem.rejected(row, parsedAmount, "Divisa inválida (formato ISO 4217 de 3 letras)");
		}

		LocalDate operationDate = tryParseDate(row.operationDate());
		if (operationDate == null) {
			return ReconciliationItem.rejected(row, parsedAmount, "Fecha de operación inválida (formato yyyy-MM-dd)");
		}

		LocalDate valueDate = isBlank(row.valueDate()) ? operationDate : tryParseDate(row.valueDate());
		if (valueDate == null) {
			return ReconciliationItem.rejected(row, parsedAmount, "Fecha valor inválida (formato yyyy-MM-dd)");
		}

		if (isBlank(row.concept()) || row.concept().length() > 140) {
			return ReconciliationItem.rejected(row, parsedAmount, "Concepto obligatorio (máximo 140 caracteres)");
		}

		if (isBlank(row.channel()) || row.channel().length() > 30) {
			return ReconciliationItem.rejected(row, parsedAmount, "Canal obligatorio (máximo 30 caracteres)");
		}

		CreateMovementRequest request = new CreateMovementRequest(
				row.accountNumber(),
				movementType,
				parsedAmount,
				row.currency(),
				operationDate,
				valueDate,
				row.concept(),
				row.channel(),
				row.reference()
		);
		return ReconciliationItem.readyToApply(row, request);
	}

	private ReconciliationCsvRow trimRow(ReconciliationCsvRow row) {
		return new ReconciliationCsvRow(
				trim(row.reference()),
				trim(row.accountNumber()),
				trim(row.movementType()),
				trim(row.amount()),
				trim(row.currency()),
				trim(row.operationDate()),
				trim(row.valueDate()),
				trim(row.concept()),
				trim(row.channel())
		);
	}

	private String trim(String value) {
		return value == null ? null : value.trim();
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private BigDecimal tryParseAmount(String value) {
		if (isBlank(value)) {
			return null;
		}
		try {
			return new BigDecimal(value);
		}
		catch (NumberFormatException ex) {
			return null;
		}
	}

	private LocalDate tryParseDate(String value) {
		if (isBlank(value)) {
			return null;
		}
		try {
			return LocalDate.parse(value);
		}
		catch (DateTimeParseException ex) {
			return null;
		}
	}

}
