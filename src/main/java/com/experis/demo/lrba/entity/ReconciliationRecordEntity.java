package com.experis.demo.lrba.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(
		name = "reconciliation_records",
		indexes = {
				@Index(name = "idx_reconciliation_job_exec_id", columnList = "job_execution_id"),
				@Index(name = "idx_reconciliation_reference", columnList = "reference"),
				@Index(name = "idx_reconciliation_status", columnList = "status")
		}
)
public class ReconciliationRecordEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "job_execution_id", nullable = false, updatable = false)
	private Long jobExecutionId;

	@Column(name = "reference", length = 64)
	private String reference;

	@Column(name = "account_number", length = 34)
	private String accountNumber;

	@Column(name = "movement_type", length = 16)
	private String movementType;

	@Column(name = "amount", precision = 19, scale = 2)
	private BigDecimal amount;

	@Column(name = "currency", length = 8)
	private String currency;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", length = 20, nullable = false)
	private ReconciliationStatus status;

	@Column(name = "movement_id", length = 64)
	private String movementId;

	@Column(name = "reason", length = 255)
	private String reason;

	@Column(name = "processed_at", nullable = false, updatable = false)
	private OffsetDateTime processedAt;

	protected ReconciliationRecordEntity() {
	}

	public ReconciliationRecordEntity(
			Long jobExecutionId,
			String reference,
			String accountNumber,
			String movementType,
			BigDecimal amount,
			String currency,
			ReconciliationStatus status,
			String movementId,
			String reason,
			OffsetDateTime processedAt
	) {
		this.jobExecutionId = jobExecutionId;
		this.reference = reference;
		this.accountNumber = accountNumber;
		this.movementType = movementType;
		this.amount = amount;
		this.currency = currency;
		this.status = status;
		this.movementId = movementId;
		this.reason = reason;
		this.processedAt = processedAt;
	}

	public Long getId() {
		return id;
	}

	public Long getJobExecutionId() {
		return jobExecutionId;
	}

	public String getReference() {
		return reference;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public String getMovementType() {
		return movementType;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getCurrency() {
		return currency;
	}

	public ReconciliationStatus getStatus() {
		return status;
	}

	public String getMovementId() {
		return movementId;
	}

	public String getReason() {
		return reason;
	}

	public OffsetDateTime getProcessedAt() {
		return processedAt;
	}

}
