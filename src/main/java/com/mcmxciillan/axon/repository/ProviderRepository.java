package com.mcmxciillan.axon.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mcmxciillan.axon.model.Provider;

@Repository
public interface ProviderRepository extends JpaRepository<Provider, String> {
    Page<Provider> findByZipcodeIgnoreCase(String zipcode, Pageable pageable);

    Page<Provider> findByFirstNameIgnoreCaseAndLastNameIgnoreCase(String firstName, String lastName, Pageable pageable);

    Page<Provider> findByCityIgnoreCaseAndStateIgnoreCase(String city, String state, Pageable pageable);

    Page<Provider> findByStateIgnoreCase(String state, Pageable pageable);

    @Query("select distinct p from Provider p join ProviderTaxonomy pt on pt.providerNpi = p.npi where upper(pt.taxonomyCode) in :codes")
    Page<Provider> findByTaxonomyCodes(@Param("codes") List<String> upperCodes, Pageable pageable);

    @Query("select distinct p from Provider p join ProviderTaxonomy pt on pt.providerNpi = p.npi where upper(pt.taxonomyCode) in :codes and upper(p.state) = upper(:state)")
    Page<Provider> findByTaxonomyCodesAndState(@Param("codes") List<String> upperCodes, @Param("state") String state,
            Pageable pageable);
}
