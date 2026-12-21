package com.experis.demo.apx.repository;

import com.experis.demo.apx.entity.MovementEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovementRepository extends JpaRepository<MovementEntity, String>, JpaSpecificationExecutor<MovementEntity> {

	@Override
	@EntityGraph(attributePaths = "account")
	List<MovementEntity> findAll(Specification<MovementEntity> spec, Sort sort);

	@Override
	@EntityGraph(attributePaths = "account")
	Page<MovementEntity> findAll(Specification<MovementEntity> spec, Pageable pageable);

	@Query("SELECT m FROM MovementEntity m JOIN FETCH m.account WHERE m.movementId = :movementId")
	Optional<MovementEntity> findByMovementIdWithAccount(@Param("movementId") String movementId);

	boolean existsByReference(String reference);

}
