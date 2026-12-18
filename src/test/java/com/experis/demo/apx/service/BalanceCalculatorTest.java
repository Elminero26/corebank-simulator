package com.experis.demo.apx.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.exception.InsufficientFundsException;
import com.experis.demo.aso.dto.MovementType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class BalanceCalculatorTest {

	private final BalanceCalculator calculator = new BalanceCalculator();

	@Test
	void shouldAddAmountOnCredit() {
		AccountEntity account = activeAccount("100.00");

		BigDecimal newBalance = calculator.calculateNewBalance(account, MovementType.CREDIT, new BigDecimal("49.95"));

		assertThat(newBalance).isEqualByComparingTo("149.95");
	}

	@Test
	void shouldSubtractAmountOnDebitWhenSufficientFunds() {
		AccountEntity account = activeAccount("100.00");

		BigDecimal newBalance = calculator.calculateNewBalance(account, MovementType.DEBIT, new BigDecimal("100.00"));

		assertThat(newBalance).isEqualByComparingTo("0.00");
	}

	@Test
	void shouldThrowInsufficientFundsWhenDebitExceedsBalance() {
		AccountEntity account = activeAccount("99.99");

		assertThatThrownBy(() -> calculator.calculateNewBalance(account, MovementType.DEBIT, new BigDecimal("100.00")))
				.isInstanceOf(InsufficientFundsException.class)
				.hasMessageContaining("99.99")
				.hasMessageContaining("100.00");
	}

	private AccountEntity activeAccount(String balance) {
		return new AccountEntity(
				"ES9121000418450200051332",
				"Titular Test",
				"EUR",
				new BigDecimal(balance),
				AccountStatus.ACTIVE,
				OffsetDateTime.now(ZoneOffset.UTC)
		);
	}

}
