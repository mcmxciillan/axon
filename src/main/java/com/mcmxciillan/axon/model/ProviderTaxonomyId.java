package com.mcmxciillan.axon.model;

import java.io.Serializable;
import java.util.Objects;

public class ProviderTaxonomyId implements Serializable {
    private String providerNpi;
    private String taxonomyCode;

    public ProviderTaxonomyId() {
    }

    public ProviderTaxonomyId(String providerNpi, String taxonomyCode) {
        this.providerNpi = providerNpi;
        this.taxonomyCode = taxonomyCode;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        ProviderTaxonomyId that = (ProviderTaxonomyId) o;
        return Objects.equals(providerNpi, that.providerNpi) && Objects.equals(taxonomyCode, that.taxonomyCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(providerNpi, taxonomyCode);
    }
}
