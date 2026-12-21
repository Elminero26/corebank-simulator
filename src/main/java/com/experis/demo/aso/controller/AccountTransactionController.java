package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.PagedMovementResponse;
import com.experis.demo.aso.service.MovementService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
public class AccountTransactionController implements AccountTransactionApi {

	private final MovementService movementService;

	public AccountTransactionController(MovementService movementService) {
		this.movementService = movementService;
	}

	@Override
	public ResponseEntity<PagedMovementResponse> getAccountTransactions(
			String accountId,
			LocalDate from,
			LocalDate to,
			String type,
			BigDecimal minAmount,
			Pageable pageable
	) {
		return ResponseEntity.ok(
				movementService.searchAccountTransactions(accountId, from, to, type, minAmount, pageable)
		);
	}

}
