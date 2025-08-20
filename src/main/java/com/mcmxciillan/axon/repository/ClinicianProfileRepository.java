package com.mcmxciillan.axon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.mcmxciillan.axon.model.ClinicianProfile;

@Repository
public interface ClinicianProfileRepository extends JpaRepository<ClinicianProfile, String> {
}
