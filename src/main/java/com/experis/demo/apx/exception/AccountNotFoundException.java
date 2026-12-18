package com.experis.demo.apx.exception;

public class AccountNotFoundException extends RuntimeException {

	private final String accountNumber;

	public AccountNotFoundException(String accountNumber) {
		super("No se encontró la cuenta bancaria: " + accountNumber);
		this.accountNumber = accountNumber;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

}
