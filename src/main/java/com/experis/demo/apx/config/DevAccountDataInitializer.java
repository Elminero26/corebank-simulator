package com.experis.demo.apx.config;

import com.experis.demo.apx.entity.AccountEntity;
import com.experis.demo.apx.entity.AccountStatus;
import com.experis.demo.apx.repository.AccountRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!postgres")
public class DevAccountDataInitializer implements ApplicationRunner {

	private final AccountRepository accountRepository;

	public DevAccountDataInitializer(AccountRepository accountRepository) {
		this.accountRepository = accountRepository;
	}

	@Override
	public void run(ApplicationArguments args) {
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

		List<AccountEntity> seedAccounts = List.of(
				new AccountEntity(
						"ES9121000418450200051332",
						"Cuenta Operativa Principal",
						"EUR",
						new BigDecimal("1000.00"),
						AccountStatus.ACTIVE,
						now
				),
				new AccountEntity(
						"ES7921000813610123456789",
						"Cuenta Nómina Secundaria",
						"EUR",
						new BigDecimal("50.00"),
						AccountStatus.ACTIVE,
						now
				),
				new AccountEntity(
						"ES1021000418450200099999",
						"Cuenta Bloqueada de Prueba",
						"EUR",
						new BigDecimal("500.00"),
						AccountStatus.BLOCKED,
						now
				),
				new AccountEntity(
						"US64SVBKUS6S3300958879",
						"Cuenta Divisa USD",
						"USD",
						new BigDecimal("2500.00"),
						AccountStatus.ACTIVE,
						now
				)
		);

		for (AccountEntity account : seedAccounts) {
			if (!accountRepository.existsById(account.getAccountNumber())) {
				accountRepository.save(account);
			}
		}
	}

}
