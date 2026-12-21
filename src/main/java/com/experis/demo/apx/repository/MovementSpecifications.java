package com.experis.demo.apx.repository;

import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.jpa.domain.Specification;

public final class MovementSpecifications {

	private MovementSpecifications() {
	}

	public static Specification<MovementEntity> hasAccountNumber(String accountNumber) {
		if (accountNumber == null || accountNumber.isBlank()) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.equal(root.get("account").get("accountNumber"), accountNumber);
	}

	public static Specification<MovementEntity> hasMovementType(MovementType movementType) {
		if (movementType == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.equal(root.get("movementType"), movementType);
	}

	public static Specification<MovementEntity> hasStatus(MovementStatus status) {
		if (status == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.equal(root.get("status"), status);
	}

	public static Specification<MovementEntity> hasOperationDateFrom(LocalDate from) {
		if (from == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("operationDate"), from);
	}

	public static Specification<MovementEntity> hasOperationDateTo(LocalDate to) {
		if (to == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("operationDate"), to);
	}

	public static Specification<MovementEntity> hasMinAmount(BigDecimal minAmount) {
		if (minAmount == null) {
			return Specification.unrestricted();
		}
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("amount"), minAmount);
	}

}
