package com.experis.demo.apx.service;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.exception.AccountNotFoundException;
import com.experis.demo.apx.mapper.MovementMapper;
import com.experis.demo.apx.repository.AccountRepository;
import com.experis.demo.aso.dto.AccountListResponse;
import com.experis.demo.aso.dto.AccountResponse;
import com.experis.demo.aso.service.AccountService;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountApxService implements AccountService {

	private final AccountRepository accountRepository;
	private final MovementMapper movementMapper;

	public AccountApxService(AccountRepository accountRepository, MovementMapper movementMapper) {
		this.accountRepository = accountRepository;
		this.movementMapper = movementMapper;
	}

	@Override
	@Transactional(readOnly = true)
	public AccountListResponse listAccounts() {
		List<AccountResponse> accounts = accountRepository
				.findAll(Sort.by(Sort.Direction.ASC, "accountNumber"))
				.stream()
				.map(movementMapper::toAccountResponse)
				.toList();
		return AccountListResponse.of(accounts);
	}

	@Override
	@Transactional(readOnly = true)
	public AccountResponse getAccountByNumber(String accountNumber) {
		AccountEntity account = accountRepository.findById(accountNumber)
				.orElseThrow(() -> new AccountNotFoundException(accountNumber));
		return movementMapper.toAccountResponse(account);
	}

}
