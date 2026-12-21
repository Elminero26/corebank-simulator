package com.experis.demo.apx.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import com.experis.demo.apx.exception.InvalidTransactionFilterException;
import com.experis.demo.apx.mapper.MovementMapper;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.dto.PagedMovementResponse;
import com.experis.demo.aso.exception.MovementNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
@DisplayName("MovementApxService - Pruebas unitarias de lógica online")
class MovementApxServiceTest {

	private static final String ACCOUNT_EUR = "ES9121000418450200051332";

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

	@Nested
	@DisplayName("Alta de movimientos (createMovement)")
	class CreateMovementTests {

		@Test
		void shouldLockAccountCalculateDebitBalanceAndDefaultValueDate() {
			AccountEntity account = account(ACCOUNT_EUR, "EUR", "500.00", AccountStatus.ACTIVE);
			when(accountRepository.findByAccountNumberForUpdate(ACCOUNT_EUR)).thenReturn(Optional.of(account));
			when(accountRepository.save(any(AccountEntity.class))).thenAnswer(inv -> inv.getArgument(0));
			when(movementRepository.save(any(MovementEntity.class))).thenAnswer(inv -> inv.getArgument(0));

			CreateMovementRequest request = new CreateMovementRequest(
					ACCOUNT_EUR,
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

			ArgumentCaptor<MovementEntity> movementCaptor = ArgumentCaptor.forClass(MovementEntity.class);
			verify(accountRepository).findByAccountNumberForUpdate(ACCOUNT_EUR);
			verify(accountRepository).save(account);
			verify(movementRepository).save(movementCaptor.capture());
			assertThat(movementCaptor.getValue().getBalanceAfter()).isEqualByComparingTo("374.50");
			assertThat(movementCaptor.getValue().getReference()).isEqualTo("REF-1");
		}

		@Test
		void shouldApplyCreditAndPreserveExplicitValueDate() {
			AccountEntity account = account(ACCOUNT_EUR, "EUR", "100.00", AccountStatus.ACTIVE);
			when(accountRepository.findByAccountNumberForUpdate(ACCOUNT_EUR)).thenReturn(Optional.of(account));
			when(accountRepository.save(any(AccountEntity.class))).thenAnswer(inv -> inv.getArgument(0));
			when(movementRepository.save(any(MovementEntity.class))).thenAnswer(inv -> inv.getArgument(0));

			CreateMovementRequest request = new CreateMovementRequest(
					ACCOUNT_EUR,
					MovementType.CREDIT,
					new BigDecimal("250.25"),
					"EUR",
					LocalDate.of(2026, 12, 18),
					LocalDate.of(2026, 12, 21),
					"Ingreso transferencia",
					"WEB",
					null
			);

			MovementResponse response = service.createMovement(request);

			assertThat(response.balanceAfter()).isEqualByComparingTo("350.25");
			assertThat(response.valueDate()).isEqualTo(LocalDate.of(2026, 12, 21));
			assertThat(response.reference()).isNull();
			assertThat(account.getBalance()).isEqualByComparingTo("350.25");
		}

		@Test
		void shouldAllowDebitEqualToExactAvailableBalanceLeavingZero() {
			AccountEntity account = account(ACCOUNT_EUR, "EUR", "50.00", AccountStatus.ACTIVE);
			when(accountRepository.findByAccountNumberForUpdate(ACCOUNT_EUR)).thenReturn(Optional.of(account));
			when(accountRepository.save(any(AccountEntity.class))).thenAnswer(inv -> inv.getArgument(0));
			when(movementRepository.save(any(MovementEntity.class))).thenAnswer(inv -> inv.getArgument(0));

			CreateMovementRequest request = new CreateMovementRequest(
					ACCOUNT_EUR,
					MovementType.DEBIT,
					new BigDecimal("50.00"),
					"EUR",
					LocalDate.of(2026, 12, 18),
					null,
					"Retirada total",
					"ATM",
					"REF-ZERO"
			);

			MovementResponse response = service.createMovement(request);

			assertThat(response.balanceAfter()).isEqualByComparingTo("0.00");
			assertThat(account.getBalance()).isEqualByComparingTo("0.00");
		}

		@Test
		void shouldThrowAccountNotFoundWhenAccountDoesNotExist() {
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
			verify(accountRepository, never()).save(any());
			verify(movementRepository, never()).save(any());
		}

		@ParameterizedTest(name = "Cuenta en estado {0} -> AccountInactiveException")
		@EnumSource(value = AccountStatus.class, names = { "BLOCKED", "CLOSED" })
		void shouldThrowAccountInactiveWhenAccountIsNotActive(AccountStatus inactiveStatus) {
			AccountEntity account = account(ACCOUNT_EUR, "EUR", "500.00", inactiveStatus);
			when(accountRepository.findByAccountNumberForUpdate(ACCOUNT_EUR)).thenReturn(Optional.of(account));

			CreateMovementRequest request = new CreateMovementRequest(
					ACCOUNT_EUR,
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
					.isInstanceOf(AccountInactiveException.class)
					.hasMessageContaining(inactiveStatus.name());
			verify(accountRepository, never()).save(any());
			verify(movementRepository, never()).save(any());
		}

		@Test
		void shouldThrowCurrencyMismatchWhenCurrencyDiffersFromAccount() {
			AccountEntity account = account(ACCOUNT_EUR, "EUR", "500.00", AccountStatus.ACTIVE);
			when(accountRepository.findByAccountNumberForUpdate(ACCOUNT_EUR)).thenReturn(Optional.of(account));

			CreateMovementRequest request = new CreateMovementRequest(
					ACCOUNT_EUR,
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
					.isInstanceOf(CurrencyMismatchException.class)
					.hasMessageContaining("USD")
					.hasMessageContaining("EUR");
			verify(accountRepository, never()).save(any());
			verify(movementRepository, never()).save(any());
		}

		@Test
		void shouldThrowInsufficientFundsWithoutPersistingOrAlteringBalance() {
			AccountEntity account = account(ACCOUNT_EUR, "EUR", "50.00", AccountStatus.ACTIVE);
			when(accountRepository.findByAccountNumberForUpdate(ACCOUNT_EUR)).thenReturn(Optional.of(account));

			CreateMovementRequest request = new CreateMovementRequest(
					ACCOUNT_EUR,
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
			assertThat(account.getBalance()).isEqualByComparingTo("50.00");
			verify(accountRepository, never()).save(any());
			verify(movementRepository, never()).save(any());
		}

	}

	@Nested
	@DisplayName("Consultas de movimientos (listMovements / getMovementById)")
	class QueryMovementTests {

		@Test
		@SuppressWarnings("unchecked")
		void shouldListMovementsWithFiltersOrderedByCreatedAtDesc() {
			AccountEntity account = account(ACCOUNT_EUR, "EUR", "850.00", AccountStatus.ACTIVE);
			MovementEntity entity = new MovementEntity(
					"MOV-100",
					account,
					MovementType.DEBIT,
					new BigDecimal("150.00"),
					new BigDecimal("850.00"),
					"EUR",
					LocalDate.of(2026, 12, 18),
					LocalDate.of(2026, 12, 18),
					"Cargo",
					"WEB",
					"REF-100",
					MovementStatus.POSTED,
					OffsetDateTime.now(ZoneOffset.UTC)
			);
			when(movementRepository.findAll(any(Specification.class), eq(Sort.by(Sort.Direction.DESC, "createdAt"))))
					.thenReturn(List.of(entity));

			MovementListResponse result = service.listMovements(ACCOUNT_EUR, MovementType.DEBIT, MovementStatus.POSTED);

			assertThat(result.total()).isEqualTo(1);
			assertThat(result.data()).hasSize(1);
			assertThat(result.data().get(0).movementId()).isEqualTo("MOV-100");
			assertThat(result.data().get(0).balanceAfter()).isEqualByComparingTo("850.00");
		}

		@Test
		@SuppressWarnings("unchecked")
		void shouldReturnEmptyListWhenNoMovementsMatch() {
			when(movementRepository.findAll(any(Specification.class), eq(Sort.by(Sort.Direction.DESC, "createdAt"))))
					.thenReturn(List.of());

			MovementListResponse result = service.listMovements("   ", null, null);

			assertThat(result.total()).isZero();
			assertThat(result.data()).isEmpty();
		}

		@Test
		void shouldReturnMovementWhenFoundById() {
			AccountEntity account = account(ACCOUNT_EUR, "EUR", "900.00", AccountStatus.ACTIVE);
			MovementEntity entity = new MovementEntity(
					"MOV-200",
					account,
					MovementType.CREDIT,
					new BigDecimal("100.00"),
					new BigDecimal("900.00"),
					"EUR",
					LocalDate.of(2026, 12, 18),
					LocalDate.of(2026, 12, 18),
					"Abono",
					"BRANCH",
					"REF-200",
					MovementStatus.POSTED,
					OffsetDateTime.now(ZoneOffset.UTC)
			);
			when(movementRepository.findByMovementIdWithAccount("MOV-200")).thenReturn(Optional.of(entity));

			MovementResponse response = service.getMovementById("MOV-200");

			assertThat(response.movementId()).isEqualTo("MOV-200");
			assertThat(response.accountNumber()).isEqualTo(ACCOUNT_EUR);
		}

		@Test
		void shouldThrowMovementNotFoundWhenIdDoesNotExist() {
			when(movementRepository.findByMovementIdWithAccount("MOV-MISSING")).thenReturn(Optional.empty());

			assertThatThrownBy(() -> service.getMovementById("MOV-MISSING"))
					.isInstanceOf(MovementNotFoundException.class)
					.hasMessageContaining("MOV-MISSING");
		}

	}

	@Nested
	@DisplayName("Búsqueda filtrada y paginada por cuenta (searchAccountTransactions)")
	class SearchAccountTransactionsTests {

		@ParameterizedTest(name = "Tipo válido: {0}")
		@ValueSource(strings = { "INGRESO", "CARGO", "CREDIT", "DEBIT", "ingreso", "cargo" })
		@SuppressWarnings("unchecked")
		void shouldAcceptIngresoCargoCreditAndDebitTypesAndCapPageSize(String type) {
			AccountEntity acc = account(ACCOUNT_EUR, "EUR", "500.00", AccountStatus.ACTIVE);
			MovementEntity entity = new MovementEntity(
					"MOV-P1", acc, MovementType.CREDIT, new BigDecimal("120.00"), new BigDecimal("620.00"),
					"EUR", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10),
					"Ingreso", "WEB", "REF-P1", MovementStatus.POSTED, OffsetDateTime.now(ZoneOffset.UTC)
			);
			when(accountRepository.existsById(ACCOUNT_EUR)).thenReturn(true);
			when(movementRepository.findAll(any(Specification.class), any(Pageable.class)))
					.thenReturn(new PageImpl<>(List.of(entity), PageRequest.of(0, 100), 1));

			PagedMovementResponse response = service.searchAccountTransactions(
					ACCOUNT_EUR,
					LocalDate.of(2026, 12, 1),
					LocalDate.of(2026, 12, 31),
					type,
					new BigDecimal("50.00"),
					PageRequest.of(0, 500, Sort.by(Sort.Direction.DESC, "amount"))
			);

			ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
			verify(movementRepository).findAll(any(Specification.class), pageableCaptor.capture());
			assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(MovementApxService.MAX_PAGE_SIZE);
			assertThat(response.data()).hasSize(1);
			assertThat(response.pagination().totalElements()).isEqualTo(1);
			assertThat(response.pagination().first()).isTrue();
			assertThat(response.pagination().last()).isTrue();
		}

		@Test
		void shouldThrowAccountNotFoundWhenSearchingTransactionsOfUnknownAccount() {
			when(accountRepository.existsById("ES0000000000000000000000")).thenReturn(false);

			assertThatThrownBy(() -> service.searchAccountTransactions(
					"ES0000000000000000000000", null, null, null, null, PageRequest.of(0, 10)))
					.isInstanceOf(AccountNotFoundException.class);
		}

		@Test
		void shouldThrowInvalidFilterWhenFromDateIsAfterToDate() {
			when(accountRepository.existsById(ACCOUNT_EUR)).thenReturn(true);

			assertThatThrownBy(() -> service.searchAccountTransactions(
					ACCOUNT_EUR,
					LocalDate.of(2026, 12, 25),
					LocalDate.of(2026, 12, 10),
					null,
					null,
					PageRequest.of(0, 10)))
					.isInstanceOf(InvalidTransactionFilterException.class)
					.hasMessageContaining("from");
		}

		@Test
		void shouldThrowInvalidFilterWhenTypeOrMinAmountOrSortFieldIsInvalid() {
			when(accountRepository.existsById(ACCOUNT_EUR)).thenReturn(true);

			assertThatThrownBy(() -> service.searchAccountTransactions(
					ACCOUNT_EUR, null, null, "TRANSFER", null, PageRequest.of(0, 10)))
					.isInstanceOf(InvalidTransactionFilterException.class)
					.hasMessageContaining("INGRESO");

			assertThatThrownBy(() -> service.searchAccountTransactions(
					ACCOUNT_EUR, null, null, null, new BigDecimal("0.00"), PageRequest.of(0, 10)))
					.isInstanceOf(InvalidTransactionFilterException.class)
					.hasMessageContaining("mayor que 0");

			assertThatThrownBy(() -> service.searchAccountTransactions(
					ACCOUNT_EUR, null, null, null, null,
					PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "unknownField"))))
					.isInstanceOf(InvalidTransactionFilterException.class)
					.hasMessageContaining("unknownField");
		}

	}

	private AccountEntity account(String number, String currency, String balance, AccountStatus status) {
		return new AccountEntity(
				number,
				"Titular Test",
				currency,
				new BigDecimal(balance),
				status,
				OffsetDateTime.now(ZoneOffset.UTC)
		);
	}

}
