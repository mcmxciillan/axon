package com.mcmxciillan.axon.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "case_members")
@IdClass(CaseMemberId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CaseMember {
    @Id
    private String caseId;

    @Id
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseRole role = CaseRole.MEMBER;
}
