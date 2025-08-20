package com.mcmxciillan.axon.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClinicianProfile {
    @Id
    private String npi; // ties to Provider
    private String bio;
    private String specialties; // comma-separated for MVP
    private String website;
    private String email;
}
