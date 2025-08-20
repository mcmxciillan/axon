package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mcmxciillan.axon.model.CaseMember;
import com.mcmxciillan.axon.model.CaseMemberId;

public interface CaseMemberRepository extends JpaRepository<CaseMember, CaseMemberId> {
    List<CaseMember> findByCaseId(String caseId);

    boolean existsByCaseIdAndUsername(String caseId, String username);
}
