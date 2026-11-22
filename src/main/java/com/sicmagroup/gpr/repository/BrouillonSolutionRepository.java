package com.sicmagroup.gpr.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.sicmagroup.gpr.domain.model.BrouillonSolution;

public interface BrouillonSolutionRepository extends JpaRepository<BrouillonSolution, Long> {

    List<BrouillonSolution> findByClaimIdAndUserIdOrderByCreatedAtDesc(Long claimId, Long userId);

    List<BrouillonSolution> findByClaimId(Long claimId);

    long countByClaimIdAndUserId(Long claimId, Long userId);

    @Transactional
    void deleteByClaimId(Long claimId);
}
