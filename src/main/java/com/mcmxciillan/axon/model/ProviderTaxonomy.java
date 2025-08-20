package com.mcmxciillan.axon.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@IdClass(ProviderTaxonomyId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProviderTaxonomy {
    @Id
    private String providerNpi;
    @Id
    private String taxonomyCode;
    @Column(name = "is_primary")
    private boolean primary;
}
