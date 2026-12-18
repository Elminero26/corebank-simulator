package com.experis.demo.apx.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

@Entity
@Table(name = "accounts")
public class AccountEntity {

	@Id
	@Column(name = "account_number", length = 34, nullable = false, updatable = false)
	private String accountNumber;

	@Column(name = "holder_name", length = 120, nullable = false)
	private String holderName;

	@Column(name = "currency", length = 3, nullable = false)
	private String currency;

	@Column(name = "balance", precision = 19, scale = 2, nullable = false)
	private BigDecimal balance;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", length = 20, nullable = false)
	private AccountStatus status;

	@Version
	@Column(name = "version", nullable = false)
	private Long version;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	protected AccountEntity() {
	}

	public AccountEntity(
			String accountNumber,
			String holderName,
			String currency,
			BigDecimal balance,
			AccountStatus status,
			OffsetDateTime createdAt
	) {
		this.accountNumber = accountNumber;
		this.holderName = holderName;
		this.currency = currency;
		this.balance = balance.setScale(2, RoundingMode.HALF_UP);
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = createdAt;
	}

	public void updateBalance(BigDecimal newBalance, OffsetDateTime timestamp) {
		this.balance = newBalance.setScale(2, RoundingMode.HALF_UP);
		this.updatedAt = timestamp;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public String getHolderName() {
		return holderName;
	}

	public String getCurrency() {
		return currency;
	}

	public BigDecimal getBalance() {
		return balance;
	}

	public AccountStatus getStatus() {
		return status;
	}

	public Long getVersion() {
		return version;
	}

	public OffsetDateTime getCreatedAt() {
		return createdAt;
	}

	public OffsetDateTime getUpdatedAt() {
		return updatedAt;
	}

}
