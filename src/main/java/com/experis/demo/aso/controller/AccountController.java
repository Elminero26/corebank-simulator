package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.AccountListResponse;
import com.experis.demo.aso.dto.AccountResponse;
import com.experis.demo.aso.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
public class AccountController implements AccountApi {

	private final AccountService accountService;

	public AccountController(AccountService accountService) {
		this.accountService = accountService;
	}

	@Override
	public ResponseEntity<AccountListResponse> listAccounts() {
		return ResponseEntity.ok(accountService.listAccounts());
	}

	@Override
	public ResponseEntity<AccountResponse> getAccountByNumber(String accountNumber) {
		return ResponseEntity.ok(accountService.getAccountByNumber(accountNumber));
	}

}
