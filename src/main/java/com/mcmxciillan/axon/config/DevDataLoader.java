package com.mcmxciillan.axon.config;

import java.io.InputStream;
import java.util.Iterator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mcmxciillan.axon.model.Provider;
import com.mcmxciillan.axon.model.ProviderTaxonomy;
import com.mcmxciillan.axon.model.ProviderTaxonomyId;
import com.mcmxciillan.axon.model.Taxonomy;
import com.mcmxciillan.axon.repository.ProviderRepository;
import com.mcmxciillan.axon.repository.ProviderTaxonomyRepository;
import com.mcmxciillan.axon.repository.TaxonomyRepository;

@Configuration
@Profile("dev")
public class DevDataLoader {

    private static final Logger log = LoggerFactory.getLogger(DevDataLoader.class);

    @Bean
    CommandLineRunner seedProviders(ProviderRepository providerRepository,
            TaxonomyRepository taxonomyRepository,
            ProviderTaxonomyRepository providerTaxonomyRepository,
            ObjectMapper objectMapper) {
        return args -> {
            if (providerRepository.count() > 0) {
                log.info("Provider table not empty; skipping seed");
                return;
            }
            ClassPathResource resource = new ClassPathResource("provider.json");
            if (!resource.exists()) {
                log.warn("provider.json not found on classpath; skipping seed");
                return;
            }
            try (InputStream is = resource.getInputStream()) {
                JsonNode root = objectMapper.readTree(is);
                JsonNode results = root.path("results");
                if (!results.isArray() || results.isEmpty()) {
                    log.info("No results in provider.json; nothing to seed");
                    return;
                }
                int saved = 0;
                Iterator<JsonNode> it = results.elements();
                while (it.hasNext()) {
                    JsonNode r = it.next();
                    String npi = textOrNull(r, "number");
                    if (npi == null)
                        continue;
                    boolean exists = providerRepository.existsById(npi);

                    JsonNode basic = r.path("basic");
                    Provider p = new Provider();
                    p.setNpi(npi);
                    p.setFirstName(textOrNull(basic, "first_name"));
                    p.setLastName(textOrNull(basic, "last_name"));
                    String sex = textOrNull(basic, "sex");
                    p.setSex(sex != null && !sex.isEmpty() ? sex.charAt(0) : '\0');
                    p.setCredential(textOrNull(basic, "credential"));
                    String status = textOrNull(basic, "status");
                    p.setStatus(status != null && !status.isEmpty() ? status.charAt(0) : '\0');

                    // pick LOCATION address if present, else first
                    JsonNode addresses = r.path("addresses");
                    JsonNode addrNode = null;
                    if (addresses.isArray() && !addresses.isEmpty()) {
                        for (JsonNode a : addresses) {
                            if ("LOCATION".equalsIgnoreCase(textOrNull(a, "address_purpose"))) {
                                addrNode = a;
                                break;
                            }
                        }
                        if (addrNode == null) {
                            addrNode = addresses.get(0);
                        }
                    }

                    if (addrNode != null) {
                        p.setAddress(textOrNull(addrNode, "address_1"));
                        p.setCity(textOrNull(addrNode, "city"));
                        p.setState(textOrNull(addrNode, "state"));
                        String postal = textOrNull(addrNode, "postal_code");
                        if (postal != null) {
                            String digits = postal.replaceAll("\\D", "");
                            p.setZipcode(digits.length() >= 5 ? digits.substring(0, 5) : digits);
                        }
                        p.setPhoneNumber(textOrNull(addrNode, "telephone_number"));
                    }

                    if (!exists) {
                        providerRepository.save(p);
                        saved++;
                    }

                    // taxonomies
                    JsonNode taxonomies = r.path("taxonomies");
                    if (taxonomies.isArray()) {
                        for (JsonNode tNode : taxonomies) {
                            String code = textOrNull(tNode, "code");
                            if (code == null)
                                continue;
                            String desc = textOrNull(tNode, "desc");
                            String state = textOrNull(tNode, "state");
                            String license = textOrNull(tNode, "license");

                            if (!taxonomyRepository.existsById(code)) {
                                taxonomyRepository.save(new Taxonomy(code, desc, state, license));
                            }

                            boolean primary = tNode.path("primary").asBoolean(false);
                            ProviderTaxonomyId ptId = new ProviderTaxonomyId(npi, code);
                            if (!providerTaxonomyRepository.existsById(ptId)) {
                                providerTaxonomyRepository.save(new ProviderTaxonomy(npi, code, primary));
                            }
                        }
                    }
                }
                log.info("Seeded {} provider(s) from provider.json", saved);
            } catch (Exception e) {
                log.warn("Failed to seed providers from provider.json", e);
            }
        };
    }

    private static String textOrNull(JsonNode node, String field) {
        if (node == null)
            return null;
        JsonNode v = node.get(field);
        return (v == null || v.isNull()) ? null : v.asText();
    }
}
