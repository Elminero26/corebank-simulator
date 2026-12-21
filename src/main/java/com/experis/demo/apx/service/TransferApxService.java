package com.experis.demo.apx.service;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.apx.exception.AccountInactiveException;
import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.exception.CurrencyMismatchException;
import com.experis.demo.apx.exception.SameAccountTransferException;
import com.experis.demo.apx.mapper.MovementMapper;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.CreateTransferRequest;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.dto.TransferResponse;
import com.experis.demo.aso.service.TransferService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferApxService implements TransferService {

	private static final Logger log = LoggerFactory.getLogger(TransferApxService.class);

	private final AccountRepository accountRepository;
	private final MovementRepository movementRepository;
	private final BalanceCalculator balanceCalculator;
	private final MovementMapper movementMapper;

	public TransferApxService(
			AccountRepository accountRepository,
			MovementRepository movementRepository,
			BalanceCalculator balanceCalculator,
			MovementMapper movementMapper
	) {
		this.accountRepository = accountRepository;
		this.movementRepository = movementRepository;
		this.balanceCalculator = balanceCalculator;
		this.movementMapper = movementMapper;
	}

	@Override
	@Transactional
	public TransferResponse executeTransfer(CreateTransferRequest request) {
		String sourceId = request.sourceAccountNumber();
		String destinationId = request.destinationAccountNumber();

		if (sourceId.equals(destinationId)) {
			throw new SameAccountTransferException(sourceId);
		}

		// Bloqueo pesimista en orden alfabético determinista para prevenir deadlocks en transferencias cruzadas
		String firstToLock = sourceId.compareTo(destinationId) < 0 ? sourceId : destinationId;
		String secondToLock = sourceId.compareTo(destinationId) < 0 ? destinationId : sourceId;

		AccountEntity firstAccount = accountRepository.findByAccountNumberForUpdate(firstToLock)
				.orElseThrow(() -> new AccountNotFoundException(firstToLock));
		AccountEntity secondAccount = accountRepository.findByAccountNumberForUpdate(secondToLock)
				.orElseThrow(() -> new AccountNotFoundException(secondToLock));

		AccountEntity source = firstToLock.equals(sourceId) ? firstAccount : secondAccount;
		AccountEntity destination = firstToLock.equals(destinationId) ? firstAccount : secondAccount;

		validateAccountOperational(source, request.currency());
		validateAccountOperational(destination, request.currency());

		BigDecimal newSourceBalance = balanceCalculator.calculateNewBalance(source, MovementType.DEBIT, request.amount());
		BigDecimal newDestinationBalance = balanceCalculator.calculateNewBalance(destination, MovementType.CREDIT, request.amount());

		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		LocalDate operationDate = request.operationDate() != null
				? request.operationDate()
				: LocalDate.now(ZoneOffset.UTC);

		source.updateBalance(newSourceBalance, now);
		destination.updateBalance(newDestinationBalance, now);
		accountRepository.save(source);
		accountRepository.save(destination);

		String transferId = "TRF-" + UUID.randomUUID();
		String baseReference = (request.reference() != null && !request.reference().isBlank())
				? request.reference().trim()
				: transferId;

		MovementEntity debitMovement = new MovementEntity(
				"MOV-" + UUID.randomUUID(),
				source,
				MovementType.DEBIT,
				request.amount(),
				newSourceBalance,
				request.currency(),
				operationDate,
				operationDate,
				request.concept(),
				request.channel(),
				buildLinkedReference(baseReference, "-OUT"),
				MovementStatus.POSTED,
				now
		);

		MovementEntity creditMovement = new MovementEntity(
				"MOV-" + UUID.randomUUID(),
				destination,
				MovementType.CREDIT,
				request.amount(),
				newDestinationBalance,
				request.currency(),
				operationDate,
				operationDate,
				request.concept(),
				request.channel(),
				buildLinkedReference(baseReference, "-IN"),
				MovementStatus.POSTED,
				now
		);

		MovementEntity savedDebit = movementRepository.save(debitMovement);
		MovementEntity savedCredit = movementRepository.save(creditMovement);

		log.info("Transferencia atómica completada: transferId={} source={} dest={} amount={} {}",
				transferId, sourceId, destinationId, request.amount(), request.currency());

		return new TransferResponse(
				transferId,
				"COMPLETED",
				request.amount(),
				request.currency(),
				request.concept(),
				request.channel(),
				operationDate,
				now,
				movementMapper.toResponse(savedDebit),
				movementMapper.toResponse(savedCredit)
		);
	}

	private void validateAccountOperational(AccountEntity account, String currency) {
		if (account.getStatus() != AccountStatus.ACTIVE) {
			throw new AccountInactiveException(account.getAccountNumber(), account.getStatus());
		}
		if (!account.getCurrency().equals(currency)) {
			throw new CurrencyMismatchException(account.getAccountNumber(), account.getCurrency(), currency);
		}
	}

	private String buildLinkedReference(String baseReference, String suffix) {
		int maxBaseLength = 64 - suffix.length();
		String safeBase = baseReference.length() > maxBaseLength
				? baseReference.substring(0, maxBaseLength)
				: baseReference;
		return safeBase + suffix;
	}

}
