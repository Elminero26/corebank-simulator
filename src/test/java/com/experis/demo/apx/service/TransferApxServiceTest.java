package com.experis.demo.apx.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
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
import com.experis.demo.apx.exception.SameAccountTransferException;
import com.experis.demo.apx.mapper.MovementMapper;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.CreateTransferRequest;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.dto.TransferResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransferApxService - Pruebas unitarias de transferencias y bloqueo anti-deadlock")
class TransferApxServiceTest {

	private static final String ACC_LOWER = "ES7921000813610123456789";
	private static final String ACC_HIGHER = "ES9121000418450200051332";

	@Mock
	private AccountRepository accountRepository;

	@Mock
	private MovementRepository movementRepository;

	private TransferApxService service;

	@BeforeEach
	void setUp() {
		service = new TransferApxService(
				accountRepository,
				movementRepository,
				new BalanceCalculator(),
				new MovementMapper()
		);
	}

	@Test
	void shouldLockAccountsInDeterministicLexicographicalOrderAndCreateBothMovements() {
		// Transferimos de ACC_HIGHER -> ACC_LOWER, pero debe bloquear primero ACC_LOWER y luego ACC_HIGHER
		AccountEntity source = account(ACC_HIGHER, "EUR", "1000.00", AccountStatus.ACTIVE);
		AccountEntity dest = account(ACC_LOWER, "EUR", "50.00", AccountStatus.ACTIVE);

		when(accountRepository.findByAccountNumberForUpdate(ACC_LOWER)).thenReturn(Optional.of(dest));
		when(accountRepository.findByAccountNumberForUpdate(ACC_HIGHER)).thenReturn(Optional.of(source));
		when(accountRepository.save(any(AccountEntity.class))).thenAnswer(inv -> inv.getArgument(0));
		when(movementRepository.save(any(MovementEntity.class))).thenAnswer(inv -> inv.getArgument(0));

		CreateTransferRequest request = new CreateTransferRequest(
				ACC_HIGHER,
				ACC_LOWER,
				new BigDecimal("200.00"),
				"EUR",
				"Traspaso ahorro",
				"MOBILE",
				LocalDate.of(2026, 12, 21),
				"CLIENT-REF-1"
		);

		TransferResponse response = service.executeTransfer(request);

		assertThat(response.transferId()).startsWith("TRF-");
		assertThat(response.status()).isEqualTo("COMPLETED");
		assertThat(response.sourceMovement().movementType()).isEqualTo(MovementType.DEBIT);
		assertThat(response.sourceMovement().balanceAfter()).isEqualByComparingTo("800.00");
		assertThat(response.sourceMovement().reference()).isEqualTo("CLIENT-REF-1-OUT");
		assertThat(response.destinationMovement().movementType()).isEqualTo(MovementType.CREDIT);
		assertThat(response.destinationMovement().balanceAfter()).isEqualByComparingTo("250.00");
		assertThat(response.destinationMovement().reference()).isEqualTo("CLIENT-REF-1-IN");

		InOrder lockOrder = inOrder(accountRepository);
		lockOrder.verify(accountRepository).findByAccountNumberForUpdate(ACC_LOWER);
		lockOrder.verify(accountRepository).findByAccountNumberForUpdate(ACC_HIGHER);
	}

	@Test
	void shouldRejectSameAccountTransferWithoutTouchingDatabase() {
		CreateTransferRequest request = new CreateTransferRequest(
				ACC_HIGHER,
				ACC_HIGHER,
				new BigDecimal("50.00"),
				"EUR",
				"Misma cuenta",
				"WEB",
				null,
				null
		);

		assertThatThrownBy(() -> service.executeTransfer(request))
				.isInstanceOf(SameAccountTransferException.class);
		verify(accountRepository, never()).findByAccountNumberForUpdate(any());
	}

	@Test
	void shouldThrowWhenDestinationAccountIsMissingOrBlockedOrWrongCurrency() {
		AccountEntity source = account(ACC_HIGHER, "EUR", "1000.00", AccountStatus.ACTIVE);

		// Destino inexistente
		when(accountRepository.findByAccountNumberForUpdate(ACC_LOWER)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.executeTransfer(transferReq(ACC_HIGHER, ACC_LOWER, "100.00", "EUR")))
				.isInstanceOf(AccountNotFoundException.class);

		// Destino bloqueado
		AccountEntity blockedDest = account(ACC_LOWER, "EUR", "50.00", AccountStatus.BLOCKED);
		when(accountRepository.findByAccountNumberForUpdate(ACC_LOWER)).thenReturn(Optional.of(blockedDest));
		when(accountRepository.findByAccountNumberForUpdate(ACC_HIGHER)).thenReturn(Optional.of(source));
		assertThatThrownBy(() -> service.executeTransfer(transferReq(ACC_HIGHER, ACC_LOWER, "100.00", "EUR")))
				.isInstanceOf(AccountInactiveException.class);

		// Destino en distinta divisa
		AccountEntity usdDest = account(ACC_LOWER, "USD", "50.00", AccountStatus.ACTIVE);
		when(accountRepository.findByAccountNumberForUpdate(ACC_LOWER)).thenReturn(Optional.of(usdDest));
		assertThatThrownBy(() -> service.executeTransfer(transferReq(ACC_HIGHER, ACC_LOWER, "100.00", "EUR")))
				.isInstanceOf(CurrencyMismatchException.class);

		// Fondos insuficientes en origen
		AccountEntity activeDest = account(ACC_LOWER, "EUR", "50.00", AccountStatus.ACTIVE);
		when(accountRepository.findByAccountNumberForUpdate(ACC_LOWER)).thenReturn(Optional.of(activeDest));
		assertThatThrownBy(() -> service.executeTransfer(transferReq(ACC_HIGHER, ACC_LOWER, "1500.00", "EUR")))
				.isInstanceOf(InsufficientFundsException.class);

		verify(movementRepository, never()).save(any());
	}

	private CreateTransferRequest transferReq(String src, String dst, String amt, String cur) {
		return new CreateTransferRequest(src, dst, new BigDecimal(amt), cur, "Test", "WEB", null, null);
	}

	private AccountEntity account(String id, String currency, String balance, AccountStatus status) {
		return new AccountEntity(id, "Titular", currency, new BigDecimal(balance), status, OffsetDateTime.now(ZoneOffset.UTC));
	}

}
