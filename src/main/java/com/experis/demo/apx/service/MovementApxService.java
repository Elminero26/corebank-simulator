package com.experis.demo.apx.service;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.apx.exception.AccountInactiveException;
import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.exception.CurrencyMismatchException;
import com.experis.demo.apx.mapper.MovementMapper;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.exception.MovementNotFoundException;
import com.experis.demo.aso.service.MovementService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovementApxService implements MovementService {

	private final AccountRepository accountRepository;
	private final MovementRepository movementRepository;
	private final BalanceCalculator balanceCalculator;
	private final MovementMapper movementMapper;

	public MovementApxService(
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
	public MovementResponse createMovement(CreateMovementRequest request) {
		AccountEntity account = accountRepository.findByAccountNumberForUpdate(request.accountNumber())
				.orElseThrow(() -> new AccountNotFoundException(request.accountNumber()));

		validateAccountRules(account, request);

		BigDecimal newBalance = balanceCalculator.calculateNewBalance(account, request.movementType(), request.amount());
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
		account.updateBalance(newBalance, now);
		accountRepository.save(account);

		LocalDate effectiveValueDate = request.valueDate() != null ? request.valueDate() : request.operationDate();
		MovementEntity movement = new MovementEntity(
				"MOV-" + UUID.randomUUID(),
				account,
				request.movementType(),
				request.amount(),
				newBalance,
				request.currency(),
				request.operationDate(),
				effectiveValueDate,
				request.concept(),
				request.channel(),
				request.reference(),
				MovementStatus.POSTED,
				now
		);

		MovementEntity saved = movementRepository.save(movement);
		return movementMapper.toResponse(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public MovementListResponse listMovements(
			String accountNumber,
			MovementType movementType,
			MovementStatus status
	) {
		Specification<MovementEntity> spec = Specification.unrestricted();

		if (accountNumber != null && !accountNumber.isBlank()) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("account").get("accountNumber"), accountNumber));
		}
		if (movementType != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("movementType"), movementType));
		}
		if (status != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
		}

		List<MovementResponse> movements = movementRepository
				.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"))
				.stream()
				.map(movementMapper::toResponse)
				.toList();

		return MovementListResponse.of(movements);
	}

	@Override
	@Transactional(readOnly = true)
	public MovementResponse getMovementById(String movementId) {
		MovementEntity movement = movementRepository.findByMovementIdWithAccount(movementId)
				.orElseThrow(() -> new MovementNotFoundException(movementId));
		return movementMapper.toResponse(movement);
	}

	private void validateAccountRules(AccountEntity account, CreateMovementRequest request) {
		if (account.getStatus() != AccountStatus.ACTIVE) {
			throw new AccountInactiveException(account.getAccountNumber(), account.getStatus());
		}
		if (!account.getCurrency().equals(request.currency())) {
			throw new CurrencyMismatchException(account.getAccountNumber(), account.getCurrency(), request.currency());
		}
	}

}
