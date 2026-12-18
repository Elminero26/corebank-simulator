package com.experis.demo.apx.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.mapper.MovementMapper;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.aso.dto.AccountListResponse;
import com.experis.demo.aso.dto.AccountResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountApxService - Pruebas unitarias de consulta de cuentas y saldos")
class AccountApxServiceTest {

	@Mock
	private AccountRepository accountRepository;

	private AccountApxService service;

	@BeforeEach
	void setUp() {
		service = new AccountApxService(accountRepository, new MovementMapper());
	}

	@Test
	void shouldListAccountsOrderedByAccountNumberAscending() {
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		AccountEntity acc1 = new AccountEntity(
				"ES1021000418450200099999", "Cuenta A", "EUR", new BigDecimal("500.00"), AccountStatus.BLOCKED, now);
		AccountEntity acc2 = new AccountEntity(
				"ES9121000418450200051332", "Cuenta B", "EUR", new BigDecimal("1000.00"), AccountStatus.ACTIVE, now);

		when(accountRepository.findAll(Sort.by(Sort.Direction.ASC, "accountNumber")))
				.thenReturn(List.of(acc1, acc2));

		AccountListResponse result = service.listAccounts();

		assertThat(result.total()).isEqualTo(2);
		assertThat(result.data()).extracting(AccountResponse::accountNumber)
				.containsExactly("ES1021000418450200099999", "ES9121000418450200051332");
		verify(accountRepository).findAll(Sort.by(Sort.Direction.ASC, "accountNumber"));
	}

	@Test
	void shouldReturnEmptyAccountListWhenRepositoryIsEmpty() {
		when(accountRepository.findAll(Sort.by(Sort.Direction.ASC, "accountNumber"))).thenReturn(List.of());

		AccountListResponse result = service.listAccounts();

		assertThat(result.total()).isZero();
		assertThat(result.data()).isEmpty();
	}

	@Test
	void shouldReturnAccountDetailWhenFound() {
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		AccountEntity account = new AccountEntity(
				"ES9121000418450200051332", "Titular Principal", "EUR", new BigDecimal("750.25"), AccountStatus.ACTIVE, now);
		when(accountRepository.findById("ES9121000418450200051332")).thenReturn(Optional.of(account));

		AccountResponse response = service.getAccountByNumber("ES9121000418450200051332");

		assertThat(response.accountNumber()).isEqualTo("ES9121000418450200051332");
		assertThat(response.balance()).isEqualByComparingTo("750.25");
		assertThat(response.currency()).isEqualTo("EUR");
		assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
	}

	@Test
	void shouldThrowAccountNotFoundExceptionWhenAccountDoesNotExist() {
		when(accountRepository.findById("ES0000000000000000000000")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.getAccountByNumber("ES0000000000000000000000"))
				.isInstanceOf(AccountNotFoundException.class)
				.hasMessageContaining("ES0000000000000000000000");
	}

}
