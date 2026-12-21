package com.experis.demo.aso.service;

import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.dto.PagedMovementResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;

public interface MovementService {

	MovementResponse createMovement(CreateMovementRequest request);

	MovementListResponse listMovements(String accountNumber, MovementType movementType, MovementStatus status);

	MovementResponse getMovementById(String movementId);

	PagedMovementResponse searchAccountTransactions(
			String accountNumber,
			LocalDate from,
			LocalDate to,
			String type,
			BigDecimal minAmount,
			Pageable pageable
	);

}
