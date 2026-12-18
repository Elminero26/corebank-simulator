package com.experis.demo.apx.mapper;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.MovementEntity;
import com.experis.demo.aso.dto.AccountResponse;
import com.experis.demo.aso.dto.MovementResponse;
import org.springframework.stereotype.Component;

@Component
public class MovementMapper {

	public MovementResponse toResponse(MovementEntity entity) {
		return new MovementResponse(
				entity.getMovementId(),
				entity.getAccount().getAccountNumber(),
				entity.getMovementType(),
				entity.getAmount(),
				entity.getBalanceAfter(),
				entity.getCurrency(),
				entity.getOperationDate(),
				entity.getValueDate(),
				entity.getConcept(),
				entity.getChannel(),
				entity.getReference(),
				entity.getStatus(),
				entity.getCreatedAt()
		);
	}

	public AccountResponse toAccountResponse(AccountEntity entity) {
		return new AccountResponse(
				entity.getAccountNumber(),
				entity.getHolderName(),
				entity.getCurrency(),
				entity.getBalance(),
				entity.getStatus(),
				entity.getUpdatedAt()
		);
	}

}
