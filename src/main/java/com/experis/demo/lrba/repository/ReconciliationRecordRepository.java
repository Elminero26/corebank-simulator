package com.experis.demo.lrba.repository;

import com.experis.demo.lrba.entity.ReconciliationRecordEntity;
import com.experis.demo.lrba.entity.ReconciliationStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationRecordRepository extends JpaRepository<ReconciliationRecordEntity, Long> {

	List<ReconciliationRecordEntity> findByJobExecutionIdOrderByIdAsc(Long jobExecutionId);

	long countByJobExecutionIdAndStatus(Long jobExecutionId, ReconciliationStatus status);

}
