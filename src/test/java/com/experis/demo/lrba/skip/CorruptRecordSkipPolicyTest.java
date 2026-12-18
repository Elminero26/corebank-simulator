package com.experis.demo.lrba.skip;

import static org.assertj.core.api.Assertions.assertThat;

import com.experis.demo.lrba.exception.CorruptRecordException;
import com.experis.demo.lrba.model.ReconciliationCsvRow;
import org.junit.jupiter.api.Test;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;
import org.springframework.dao.DataAccessResourceFailureException;

class CorruptRecordSkipPolicyTest {

	private final CorruptRecordSkipPolicy policy = new CorruptRecordSkipPolicy(3);

	@Test
	void shouldSkipFlatFileParseAndCorruptRecordExceptionsBelowLimit() {
		FlatFileParseException parseException = new FlatFileParseException("bad line", "a,b", 5);
		CorruptRecordException corruptException = new CorruptRecordException(
				new ReconciliationCsvRow("REF", "", "DEBIT", "ABC", "EUR", "", "", "", ""),
				"Importe inválido"
		);

		assertThat(policy.shouldSkip(parseException, 0)).isTrue();
		assertThat(policy.shouldSkip(corruptException, 2)).isTrue();
	}

	@Test
	void shouldNotSkipWhenSkipLimitIsReached() {
		FlatFileParseException parseException = new FlatFileParseException("bad line", "a,b", 5);

		assertThat(policy.shouldSkip(parseException, 3)).isFalse();
		assertThat(policy.shouldSkip(parseException, 4)).isFalse();
	}

	@Test
	void shouldNeverSkipInfrastructureOrUnexpectedExceptions() {
		assertThat(policy.shouldSkip(new DataAccessResourceFailureException("DB down"), 0)).isFalse();
		assertThat(policy.shouldSkip(new IllegalStateException("unexpected"), 0)).isFalse();
	}

}
