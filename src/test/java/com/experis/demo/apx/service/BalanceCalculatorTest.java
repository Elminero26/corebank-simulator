package com.experis.demo.apx.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.exception.InsufficientFundsException;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.exception.ErrorCode;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("BalanceCalculator - Pruebas unitarias de cálculo de saldos y límites")
class BalanceCalculatorTest {

	private final BalanceCalculator calculator = new BalanceCalculator();

	@Nested
	@DisplayName("Operaciones CREDIT")
	class CreditTests {

		@ParameterizedTest(name = "Saldo {0} + Crédito {1} = {2}")
		@CsvSource({
				"0.00, 0.01, 0.01",
				"100.00, 49.95, 149.95",
				"999999999999.99, 0.01, 1000000000000.00",
				"10.10, 0.005, 10.11"
		})
		void shouldAddAmountCorrectlyWithRounding(String initial, String amount, String expected) {
			AccountEntity account = activeAccount(initial);

			BigDecimal newBalance = calculator.calculateNewBalance(account, MovementType.CREDIT, new BigDecimal(amount));

			assertThat(newBalance).isEqualByComparingTo(expected);
			assertThat(newBalance.scale()).isEqualTo(2);
		}

	}

	@Nested
	@DisplayName("Operaciones DEBIT y validación de fondos")
	class DebitTests {

		@ParameterizedTest(name = "Saldo {0} - Débito {1} = {2}")
		@CsvSource({
				"100.00, 100.00, 0.00",
				"0.01, 0.01, 0.00",
				"500.50, 125.25, 375.25"
		})
		void shouldSubtractAmountWhenFundsAreSufficient(String initial, String amount, String expected) {
			AccountEntity account = activeAccount(initial);

			BigDecimal newBalance = calculator.calculateNewBalance(account, MovementType.DEBIT, new BigDecimal(amount));

			assertThat(newBalance).isEqualByComparingTo(expected);
			assertThat(newBalance.scale()).isEqualTo(2);
		}

		@ParameterizedTest(name = "Saldo {0} < Débito {1} -> InsufficientFundsException")
		@CsvSource({
				"0.00, 0.01",
				"99.99, 100.00",
				"50.00, 50.01"
		})
		void shouldThrowInsufficientFundsWhenDebitExceedsBalance(String initial, String amount) {
			AccountEntity account = activeAccount(initial);

			assertThatThrownBy(() -> calculator.calculateNewBalance(account, MovementType.DEBIT, new BigDecimal(amount)))
					.isInstanceOf(InsufficientFundsException.class)
					.satisfies(ex -> {
						InsufficientFundsException ife = (InsufficientFundsException) ex;
						assertThat(ife.getErrorCode()).isEqualTo(ErrorCode.APX_INSUFFICIENT_FUNDS);
					})
					.hasMessageContaining(initial)
					.hasMessageContaining(amount);
		}

		@Test
		void shouldNotMutateAccountEntityDirectly() {
			AccountEntity account = activeAccount("200.00");

			calculator.calculateNewBalance(account, MovementType.DEBIT, new BigDecimal("50.00"));

			assertThat(account.getBalance()).isEqualByComparingTo("200.00");
		}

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
