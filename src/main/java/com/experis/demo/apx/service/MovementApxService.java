package com.experis.demo.apx.service;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.apx.exception.AccountInactiveException;
import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.exception.CurrencyMismatchException;
import com.experis.demo.apx.exception.InvalidTransactionFilterException;
import com.experis.demo.apx.mapper.MovementMapper;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.apx.repository.MovementRepository;
import com.experis.demo.apx.repository.MovementSpecifications;
import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.dto.PagedMovementResponse;
import com.experis.demo.aso.exception.MovementNotFoundException;
import com.experis.demo.aso.service.MovementService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovementApxService implements MovementService {

	public static final int MAX_PAGE_SIZE = 100;
	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
			"operationDate",
			"valueDate",
			"amount",
			"createdAt",
			"movementType",
			"status"
	);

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
		Specification<MovementEntity> spec = MovementSpecifications.hasAccountNumber(accountNumber)
				.and(MovementSpecifications.hasMovementType(movementType))
				.and(MovementSpecifications.hasStatus(status));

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

	@Override
	@Transactional(readOnly = true)
	public PagedMovementResponse searchAccountTransactions(
			String accountNumber,
			LocalDate from,
			LocalDate to,
			String type,
			BigDecimal minAmount,
			Pageable pageable
	) {
		if (!accountRepository.existsById(accountNumber)) {
			throw new AccountNotFoundException(accountNumber);
		}

		if (from != null && to != null && from.isAfter(to)) {
			throw new InvalidTransactionFilterException(
					"from",
					from,
					"La fecha 'from' (" + from + ") no puede ser posterior a la fecha 'to' (" + to + ")"
			);
		}

		if (minAmount != null && minAmount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidTransactionFilterException(
					"minAmount",
					minAmount,
					"El importe mínimo debe ser estrictamente mayor que 0"
			);
		}

		MovementType resolvedType = resolveMovementType(type);
		Pageable sanitizedPageable = sanitizePageable(pageable);

		Specification<MovementEntity> spec = MovementSpecifications.hasAccountNumber(accountNumber)
				.and(MovementSpecifications.hasOperationDateFrom(from))
				.and(MovementSpecifications.hasOperationDateTo(to))
				.and(MovementSpecifications.hasMovementType(resolvedType))
				.and(MovementSpecifications.hasMinAmount(minAmount));

		Page<MovementResponse> page = movementRepository.findAll(spec, sanitizedPageable)
				.map(movementMapper::toResponse);

		return PagedMovementResponse.fromPage(page);
	}

	private MovementType resolveMovementType(String type) {
		if (type == null || type.isBlank()) {
			return null;
		}
		return switch (type.trim().toUpperCase(Locale.ROOT)) {
			case "INGRESO", "CREDIT" -> MovementType.CREDIT;
			case "CARGO", "DEBIT" -> MovementType.DEBIT;
			default -> throw new InvalidTransactionFilterException(
					"type",
					type,
					"Tipo de transacción inválido: '" + type
							+ "'. Valores permitidos: [INGRESO, CARGO, CREDIT, DEBIT]"
			);
		};
	}

	private Pageable sanitizePageable(Pageable pageable) {
		Pageable effective = (pageable == null || pageable.isUnpaged())
				? PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "operationDate", "createdAt"))
				: pageable;

		int cappedSize = Math.min(Math.max(effective.getPageSize(), 1), MAX_PAGE_SIZE);
		Sort sort = effective.getSort().isSorted()
				? effective.getSort()
				: Sort.by(Sort.Direction.DESC, "operationDate", "createdAt");

		for (Sort.Order order : sort) {
			if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
				throw new InvalidTransactionFilterException(
						"sort",
						order.getProperty(),
						"Campo de ordenación no permitido: '" + order.getProperty()
								+ "'. Campos permitidos: " + ALLOWED_SORT_FIELDS
				);
			}
		}

		return PageRequest.of(Math.max(effective.getPageNumber(), 0), cappedSize, sort);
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
