package com.mcmxciillan.axon.model;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaseMemberId implements Serializable {
    private String caseId;
    private String username;
}
