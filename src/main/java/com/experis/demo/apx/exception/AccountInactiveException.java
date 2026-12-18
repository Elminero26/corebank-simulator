package com.experis.demo.apx.exception;

import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.aso.exception.ErrorCode;

public class AccountInactiveException extends ApxBusinessException {

	public AccountInactiveException(String accountNumber, AccountStatus status) {
		super(
				ErrorCode.APX_ACCOUNT_INACTIVE,
				"La cuenta " + accountNumber + " no permite operaciones porque su estado es " + status
		);
	}

}
