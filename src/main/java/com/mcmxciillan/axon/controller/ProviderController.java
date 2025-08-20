package com.mcmxciillan.axon.controller;

import java.util.Optional;
import java.util.Arrays;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mcmxciillan.axon.model.Provider;
import com.mcmxciillan.axon.repository.ProviderRepository;

@RestController
@RequestMapping("/providers")
public class ProviderController {

    private final ProviderRepository providerRepository;

    public ProviderController(ProviderRepository providerRepository) {
        this.providerRepository = providerRepository;
    }

    @GetMapping
    public Page<Provider> list(Pageable pageable,
            @RequestParam(value = "zipcode", required = false) String zipcode,
            @RequestParam(value = "firstName", required = false) String firstName,
            @RequestParam(value = "lastName", required = false) String lastName,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "taxonomy", required = false) String taxonomyCsv) {
        if (hasText(zipcode))
            return providerRepository.findByZipcodeIgnoreCase(zipcode, pageable);
        if (hasText(firstName) && hasText(lastName))
            return providerRepository.findByFirstNameIgnoreCaseAndLastNameIgnoreCase(firstName, lastName, pageable);
        if (hasText(city) && hasText(state))
            return providerRepository.findByCityIgnoreCaseAndStateIgnoreCase(city, state, pageable);

        Page<Provider> byTax = tryTaxonomyFilter(taxonomyCsv, state, pageable);
        if (byTax != null)
            return byTax;

        if (hasText(state))
            return providerRepository.findByStateIgnoreCase(state, pageable);
        return providerRepository.findAll(pageable);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private Page<Provider> tryTaxonomyFilter(String taxonomyCsv, String state, Pageable pageable) {
        if (!hasText(taxonomyCsv))
            return null;
        List<String> codes = Arrays.stream(taxonomyCsv.split(","))
                .map(String::trim)
                .filter(x -> !x.isEmpty())
                .map(String::toUpperCase)
                .toList();
        if (codes.isEmpty())
            return null;
        if (hasText(state))
            return providerRepository.findByTaxonomyCodesAndState(codes, state, pageable);
        return providerRepository.findByTaxonomyCodes(codes, pageable);
    }

    @GetMapping("/{npi}")
    public ResponseEntity<Provider> get(@PathVariable String npi) {
        Optional<Provider> p = providerRepository.findById(npi);
        return p.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
