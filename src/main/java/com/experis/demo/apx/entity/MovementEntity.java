package com.experis.demo.apx.entity;

import com.experis.demo.aso.dto.MovementStatus;
import com.experis.demo.aso.dto.MovementType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(
		name = "movements",
		indexes = {
				@Index(name = "idx_movements_account_number", columnList = "account_number"),
				@Index(name = "idx_movements_created_at", columnList = "created_at"),
				@Index(name = "idx_movements_status", columnList = "status"),
				@Index(name = "idx_movements_reference", columnList = "reference"),
				@Index(name = "idx_movements_operation_date", columnList = "operation_date"),
				@Index(name = "idx_movements_amount", columnList = "amount")
		}
)
public class MovementEntity {

	@Id
	@Column(name = "movement_id", length = 64, nullable = false, updatable = false)
	private String movementId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "account_number", nullable = false, updatable = false)
	private AccountEntity account;

	@Enumerated(EnumType.STRING)
	@Column(name = "movement_type", length = 16, nullable = false, updatable = false)
	private MovementType movementType;

	@Column(name = "amount", precision = 19, scale = 2, nullable = false, updatable = false)
	private BigDecimal amount;

	@Column(name = "balance_after", precision = 19, scale = 2, nullable = false, updatable = false)
	private BigDecimal balanceAfter;

	@Column(name = "currency", length = 3, nullable = false, updatable = false)
	private String currency;

	@Column(name = "operation_date", nullable = false, updatable = false)
	private LocalDate operationDate;

	@Column(name = "value_date", nullable = false, updatable = false)
	private LocalDate valueDate;

	@Column(name = "concept", length = 140, nullable = false, updatable = false)
	private String concept;

	@Column(name = "channel", length = 30, nullable = false, updatable = false)
	private String channel;

	@Column(name = "reference", length = 64, updatable = false)
	private String reference;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", length = 20, nullable = false)
	private MovementStatus status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	protected MovementEntity() {
	}

	public MovementEntity(
			String movementId,
			AccountEntity account,
			MovementType movementType,
			BigDecimal amount,
			BigDecimal balanceAfter,
			String currency,
			LocalDate operationDate,
			LocalDate valueDate,
			String concept,
			String channel,
			String reference,
			MovementStatus status,
			OffsetDateTime createdAt
	) {
		this.movementId = movementId;
		this.account = account;
		this.movementType = movementType;
		this.amount = amount.setScale(2, RoundingMode.HALF_UP);
		this.balanceAfter = balanceAfter.setScale(2, RoundingMode.HALF_UP);
		this.currency = currency;
		this.operationDate = operationDate;
		this.valueDate = valueDate;
		this.concept = concept;
		this.channel = channel;
		this.reference = reference;
		this.status = status;
		this.createdAt = createdAt;
	}

	public String getMovementId() {
		return movementId;
	}

	public AccountEntity getAccount() {
		return account;
	}

	public MovementType getMovementType() {
		return movementType;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public BigDecimal getBalanceAfter() {
		return balanceAfter;
	}

	public String getCurrency() {
		return currency;
	}

	public LocalDate getOperationDate() {
		return operationDate;
	}

	public LocalDate getValueDate() {
		return valueDate;
	}

	public String getConcept() {
		return concept;
	}

	public String getChannel() {
		return channel;
	}

	public String getReference() {
		return reference;
	}

	public MovementStatus getStatus() {
		return status;
	}

	public OffsetDateTime getCreatedAt() {
		return createdAt;
	}

}
