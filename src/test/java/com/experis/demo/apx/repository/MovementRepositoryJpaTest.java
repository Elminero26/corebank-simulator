package com.experis.demo.apx.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@DataJpaTest
class MovementRepositoryJpaTest {

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private MovementRepository movementRepository;

	@Test
	void shouldPersistAndQueryMovementsWithAccountAndFilters() {
		OffsetDateTime now = OffsetDateTime.of(2026, 12, 18, 10, 0, 0, 0, ZoneOffset.UTC);
		AccountEntity account = accountRepository.saveAndFlush(new AccountEntity(
				"ES9121000418450200051332",
				"Titular JPA",
				"EUR",
				new BigDecimal("850.00"),
				AccountStatus.ACTIVE,
				now
		));

		movementRepository.saveAndFlush(new MovementEntity(
				"MOV-JPA-1",
				account,
				MovementType.DEBIT,
				new BigDecimal("150.00"),
				new BigDecimal("850.00"),
				"EUR",
				LocalDate.of(2026, 12, 18),
				LocalDate.of(2026, 12, 18),
				"Cargo JPA",
				"MOBILE",
				"REF-JPA-1",
				MovementStatus.POSTED,
				now
		));

		assertThat(accountRepository.findByAccountNumberForUpdate("ES9121000418450200051332")).isPresent();
		assertThat(movementRepository.findByMovementIdWithAccount("MOV-JPA-1"))
				.isPresent()
				.get()
				.satisfies(m -> {
					assertThat(m.getAccount().getAccountNumber()).isEqualTo("ES9121000418450200051332");
					assertThat(m.getBalanceAfter()).isEqualByComparingTo("850.00");
				});

		Specification<MovementEntity> spec = MovementSpecifications.hasAccountNumber("ES9121000418450200051332")
				.and(MovementSpecifications.hasMovementType(MovementType.DEBIT))
				.and(MovementSpecifications.hasStatus(MovementStatus.POSTED));

		List<MovementEntity> results = movementRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"));
		assertThat(results).hasSize(1);
		assertThat(results.get(0).getMovementId()).isEqualTo("MOV-JPA-1");
	}

	@Test
	void shouldFilterByDateRangeTypeMinAmountAndPaginateInSql() {
		OffsetDateTime now = OffsetDateTime.of(2026, 12, 18, 10, 0, 0, 0, ZoneOffset.UTC);
		AccountEntity account = accountRepository.saveAndFlush(new AccountEntity(
				"ES9121000418450200051332",
				"Titular Paginacion",
				"EUR",
				new BigDecimal("1000.00"),
				AccountStatus.ACTIVE,
				now
		));

		movementRepository.saveAllAndFlush(List.of(
				movement("MOV-1", account, MovementType.CREDIT, "50.00", LocalDate.of(2026, 12, 1), now.minusDays(5)),
				movement("MOV-2", account, MovementType.CREDIT, "150.00", LocalDate.of(2026, 12, 10), now.minusDays(4)),
				movement("MOV-3", account, MovementType.CREDIT, "300.00", LocalDate.of(2026, 12, 12), now.minusDays(3)),
				movement("MOV-4", account, MovementType.CREDIT, "200.00", LocalDate.of(2026, 12, 15), now.minusDays(2)),
				movement("MOV-5", account, MovementType.DEBIT, "400.00", LocalDate.of(2026, 12, 15), now.minusDays(1))
		));

		Specification<MovementEntity> spec = MovementSpecifications.hasAccountNumber("ES9121000418450200051332")
				.and(MovementSpecifications.hasOperationDateFrom(LocalDate.of(2026, 12, 5)))
				.and(MovementSpecifications.hasOperationDateTo(LocalDate.of(2026, 12, 20)))
				.and(MovementSpecifications.hasMovementType(MovementType.CREDIT))
				.and(MovementSpecifications.hasMinAmount(new BigDecimal("100.00")));

		Page<MovementEntity> page0 = movementRepository.findAll(spec, PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "amount")));
		Page<MovementEntity> page1 = movementRepository.findAll(spec, PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "amount")));

		assertThat(page0.getTotalElements()).isEqualTo(3);
		assertThat(page0.getTotalPages()).isEqualTo(2);
		assertThat(page0.getContent()).extracting(MovementEntity::getMovementId).containsExactly("MOV-3", "MOV-4");
		assertThat(page1.getContent()).extracting(MovementEntity::getMovementId).containsExactly("MOV-2");
	}

	private MovementEntity movement(
			String id,
			AccountEntity account,
			MovementType type,
			String amount,
			LocalDate opDate,
			OffsetDateTime createdAt
	) {
		return new MovementEntity(
				id,
				account,
				type,
				new BigDecimal(amount),
				new BigDecimal("1000.00"),
				"EUR",
				opDate,
				opDate,
				"Concepto " + id,
				"WEB",
				"REF-" + id,
				MovementStatus.POSTED,
				createdAt
		);
	}

}
