package com.triagecare.triage.patient;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PatientRepository extends JpaRepository<Patient, UUID> {

    Page<Patient> findByCodeStartingWithIgnoreCase(String codePrefix, Pageable pageable);

    /** Numéro suivant de la séquence des codes patients (jamais réutilisé). */
    @Query(value = "select nextval('patient_code_seq')", nativeQuery = true)
    long nextCodeNumber();
}
