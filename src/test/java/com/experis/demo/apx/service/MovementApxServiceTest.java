package com.experis.demo.apx.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.apx.exception.AccountInactiveException;
import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.exception.CurrencyMismatchException;
import com.experis.demo.apx.exception.InsufficientFundsException;
import com.experis.demo.apx.mapper.MovementMapper;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MovementApxServiceTest {

	@Mock
	private AccountRepository accountRepository;

	@Mock
	private MovementRepository movementRepository;

	private MovementApxService service;

	@BeforeEach
	void setUp() {
		service = new MovementApxService(
				accountRepository,
				movementRepository,
				new BalanceCalculator(),
				new MovementMapper()
		);
	}

	@Test
	void createMovementShouldLockAccountCalculateBalanceAndPersistMovement() {
		AccountEntity account = new AccountEntity(
				"ES9121000418450200051332",
				"Titular",
				"EUR",
				new BigDecimal("500.00"),
				AccountStatus.ACTIVE,
				OffsetDateTime.now(ZoneOffset.UTC)
		);
		when(accountRepository.findByAccountNumberForUpdate("ES9121000418450200051332"))
				.thenReturn(Optional.of(account));
		when(accountRepository.save(any(AccountEntity.class))).thenAnswer(inv -> inv.getArgument(0));
		when(movementRepository.save(any(MovementEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		CreateMovementRequest request = new CreateMovementRequest(
				"ES9121000418450200051332",
				MovementType.DEBIT,
				new BigDecimal("125.50"),
				"EUR",
				LocalDate.of(2026, 12, 18),
				null,
				"Compra supermercado",
				"MOBILE",
				"REF-1"
		);

		MovementResponse response = service.createMovement(request);

		assertThat(response.movementId()).startsWith("MOV-");
		assertThat(response.balanceAfter()).isEqualByComparingTo("374.50");
		assertThat(response.status()).isEqualTo(MovementStatus.POSTED);
		assertThat(response.valueDate()).isEqualTo(LocalDate.of(2026, 12, 18));
		assertThat(account.getBalance()).isEqualByComparingTo("374.50");
		verify(accountRepository).findByAccountNumberForUpdate("ES9121000418450200051332");
		verify(accountRepository).save(account);
		verify(movementRepository).save(any(MovementEntity.class));
	}

	@Test
	void createMovementShouldFailWhenAccountDoesNotExist() {
		when(accountRepository.findByAccountNumberForUpdate("ES0000000000000000000000"))
				.thenReturn(Optional.empty());

		CreateMovementRequest request = new CreateMovementRequest(
				"ES0000000000000000000000",
				MovementType.CREDIT,
				new BigDecimal("10.00"),
				"EUR",
				LocalDate.of(2026, 12, 18),
				null,
				"Test",
				"WEB",
				null
		);

		assertThatThrownBy(() -> service.createMovement(request))
				.isInstanceOf(AccountNotFoundException.class);
		verify(movementRepository, never()).save(any());
	}

	@Test
	void createMovementShouldFailWhenAccountIsBlocked() {
		AccountEntity blocked = new AccountEntity(
				"ES1021000418450200099999",
				"Titular",
				"EUR",
				new BigDecimal("500.00"),
				AccountStatus.BLOCKED,
				OffsetDateTime.now(ZoneOffset.UTC)
		);
		when(accountRepository.findByAccountNumberForUpdate("ES1021000418450200099999"))
				.thenReturn(Optional.of(blocked));

		CreateMovementRequest request = new CreateMovementRequest(
				"ES1021000418450200099999",
				MovementType.CREDIT,
				new BigDecimal("50.00"),
				"EUR",
				LocalDate.of(2026, 12, 18),
				null,
				"Ingreso",
				"WEB",
				null
		);

		assertThatThrownBy(() -> service.createMovement(request))
				.isInstanceOf(AccountInactiveException.class);
		verify(movementRepository, never()).save(any());
	}

	@Test
	void createMovementShouldFailWhenCurrencyDoesNotMatchAccount() {
		AccountEntity account = new AccountEntity(
				"ES9121000418450200051332",
				"Titular",
				"EUR",
				new BigDecimal("500.00"),
				AccountStatus.ACTIVE,
				OffsetDateTime.now(ZoneOffset.UTC)
		);
		when(accountRepository.findByAccountNumberForUpdate("ES9121000418450200051332"))
				.thenReturn(Optional.of(account));

		CreateMovementRequest request = new CreateMovementRequest(
				"ES9121000418450200051332",
				MovementType.CREDIT,
				new BigDecimal("50.00"),
				"USD",
				LocalDate.of(2026, 12, 18),
				null,
				"Ingreso USD",
				"WEB",
				null
		);

		assertThatThrownBy(() -> service.createMovement(request))
				.isInstanceOf(CurrencyMismatchException.class);
		verify(movementRepository, never()).save(any());
	}

	@Test
	void createMovementShouldFailWhenFundsAreInsufficient() {
		AccountEntity account = new AccountEntity(
				"ES7921000813610123456789",
				"Titular",
				"EUR",
				new BigDecimal("50.00"),
				AccountStatus.ACTIVE,
				OffsetDateTime.now(ZoneOffset.UTC)
		);
		when(accountRepository.findByAccountNumberForUpdate("ES7921000813610123456789"))
				.thenReturn(Optional.of(account));

		CreateMovementRequest request = new CreateMovementRequest(
				"ES7921000813610123456789",
				MovementType.DEBIT,
				new BigDecimal("50.01"),
				"EUR",
				LocalDate.of(2026, 12, 18),
				null,
				"Cargo excesivo",
				"MOBILE",
				null
		);

		assertThatThrownBy(() -> service.createMovement(request))
				.isInstanceOf(InsufficientFundsException.class);
		verify(accountRepository, never()).save(any());
		verify(movementRepository, never()).save(any());
	}

}
