package com.experis.demo.aso.service;

import com.experis.demo.aso.dto.AccountListResponse;
import com.experis.demo.aso.dto.AccountResponse;

public interface AccountService {

	AccountListResponse listAccounts();

	AccountResponse getAccountByNumber(String accountNumber);

}
