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

		Specification<MovementEntity> spec = Specification.<MovementEntity>unrestricted()
				.and((root, query, cb) -> cb.equal(root.get("account").get("accountNumber"), "ES9121000418450200051332"))
				.and((root, query, cb) -> cb.equal(root.get("movementType"), MovementType.DEBIT))
				.and((root, query, cb) -> cb.equal(root.get("status"), MovementStatus.POSTED));

		List<MovementEntity> results = movementRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"));
		assertThat(results).hasSize(1);
		assertThat(results.get(0).getMovementId()).isEqualTo("MOV-JPA-1");
	}

}
