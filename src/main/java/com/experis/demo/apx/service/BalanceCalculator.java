package com.experis.demo.apx.service;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.exception.InsufficientFundsException;
import com.experis.demo.aso.dto.MovementType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

@Component
public class BalanceCalculator {

	public BigDecimal calculateNewBalance(AccountEntity account, MovementType movementType, BigDecimal amount) {
		BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);
		BigDecimal currentBalance = account.getBalance().setScale(2, RoundingMode.HALF_UP);

		if (movementType == MovementType.DEBIT) {
			if (currentBalance.compareTo(normalizedAmount) < 0) {
				throw new InsufficientFundsException(
						account.getAccountNumber(),
						currentBalance,
						normalizedAmount,
						account.getCurrency()
				);
			}
			return currentBalance.subtract(normalizedAmount);
		}

		return currentBalance.add(normalizedAmount);
	}

}
