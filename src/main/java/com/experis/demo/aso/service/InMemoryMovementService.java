package com.experis.demo.aso.service;

import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.exception.MovementNotFoundException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class InMemoryMovementService implements MovementService {

	private final Map<String, MovementResponse> movements = new ConcurrentHashMap<>();

	@Override
	public MovementResponse createMovement(CreateMovementRequest request) {
		String movementId = "MOV-" + UUID.randomUUID();
		LocalDate effectiveValueDate = request.valueDate() != null ? request.valueDate() : request.operationDate();

		MovementResponse movement = new MovementResponse(
				movementId,
				request.accountNumber(),
				request.movementType(),
				request.amount(),
				request.currency(),
				request.operationDate(),
				effectiveValueDate,
				request.concept(),
				request.channel(),
				request.reference(),
				MovementStatus.PENDING,
				OffsetDateTime.now(ZoneOffset.UTC)
		);
		movements.put(movementId, movement);
		return movement;
	}

	@Override
	public MovementListResponse listMovements(
			String accountNumber,
			MovementType movementType,
			MovementStatus status
	) {
		List<MovementResponse> filtered = movements.values().stream()
				.filter(m -> accountNumber == null || accountNumber.isBlank() || m.accountNumber().equals(accountNumber))
				.filter(m -> movementType == null || m.movementType() == movementType)
				.filter(m -> status == null || m.status() == status)
				.sorted(Comparator.comparing(MovementResponse::createdAt).reversed())
				.toList();
		return MovementListResponse.of(filtered);
	}

	@Override
	public MovementResponse getMovementById(String movementId) {
		MovementResponse movement = movements.get(movementId);
		if (movement == null) {
			throw new MovementNotFoundException(movementId);
		}
		return movement;
	}

}
