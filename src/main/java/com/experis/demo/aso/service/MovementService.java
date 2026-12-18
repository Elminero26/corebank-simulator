package com.experis.demo.aso.service;

import com.experis.demo.aso.dto.CreateMovementRequest;
import com.experis.demo.aso.dto.MovementListResponse;
import com.experis.demo.aso.dto.MovementResponse;
import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;

public interface MovementService {

	MovementResponse createMovement(CreateMovementRequest request);

	MovementListResponse listMovements(String accountNumber, MovementType movementType, MovementStatus status);

	MovementResponse getMovementById(String movementId);

}
