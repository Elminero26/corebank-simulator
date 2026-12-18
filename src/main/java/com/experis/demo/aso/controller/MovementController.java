package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import com.experis.demo.aso.service.MovementService;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Validated
@RestController
public class MovementController implements MovementApi {

	private final MovementService movementService;

	public MovementController(MovementService movementService) {
		this.movementService = movementService;
	}

	@Override
	public ResponseEntity<MovementResponse> createMovement(CreateMovementRequest request) {
		MovementResponse created = movementService.createMovement(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{movementId}")
				.buildAndExpand(created.movementId())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@Override
	public ResponseEntity<MovementListResponse> listMovements(
			String accountNumber,
			MovementType movementType,
			MovementStatus status
	) {
		return ResponseEntity.ok(movementService.listMovements(accountNumber, movementType, status));
	}

	@Override
	public ResponseEntity<MovementResponse> getMovementById(String movementId) {
		return ResponseEntity.ok(movementService.getMovementById(movementId));
	}

}
