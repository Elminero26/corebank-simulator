package com.experis.demo.apx.repository;

import com.experis.demo.apx.entity.AccountEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<AccountEntity, String> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT a FROM AccountEntity a WHERE a.accountNumber = :accountNumber")
	Optional<AccountEntity> findByAccountNumberForUpdate(@Param("accountNumber") String accountNumber);

}
