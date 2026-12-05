package com.triagecare.triage.patient;

import com.triagecare.triage.common.DomainException;
import com.triagecare.triage.common.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.UUID;

/**
 * Fiche patient (F-03). Volontairement sans nom ni coordonnées : le patient n'est identifié
 * que par un code interne (minimisation des données de santé).
 */
@Entity
@Table(name = "patient")
public class Patient {

    @Id
    private UUID id;

    @Version
    private Long version;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(name = "birth_date_estimated", nullable = false)
    private boolean birthDateEstimated;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Sex sex;

    private Boolean pregnant;

    @Column(name = "weight_kg", precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "medical_history", length = 2000)
    private String medicalHistory;

    @Column(length = 2000)
    private String allergies;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Patient() {
        // JPA
    }

    public Patient(
            String code,
            LocalDate birthDate,
            boolean birthDateEstimated,
            Sex sex,
            Boolean pregnant,
            BigDecimal weightKg,
            String medicalHistory,
            String allergies,
            Instant createdAt) {
        if (Boolean.TRUE.equals(pregnant) && sex != Sex.FEMALE) {
            throw new DomainException(ErrorCode.PREGNANCY_REQUIRES_FEMALE,
                    "Une grossesse ne peut être indiquée que pour une patiente.");
        }
        this.id = UUID.randomUUID();
        this.code = code;
        this.birthDate = birthDate;
        this.birthDateEstimated = birthDateEstimated;
        this.sex = sex;
        this.pregnant = pregnant;
        this.weightKg = weightKg;
        this.medicalHistory = medicalHistory;
        this.allergies = allergies;
        this.createdAt = createdAt;
    }

    /** Date de naissance estimée à partir d'un âge déclaré (années et mois révolus). */
    public static LocalDate estimateBirthDate(LocalDate today, int years, int months) {
        return today.minusYears(years).minusMonths(months);
    }

    /** Âge en mois révolus à la date donnée (jamais négatif). */
    public int ageInMonthsOn(LocalDate date) {
        return (int) Math.max(0, Period.between(birthDate, date).toTotalMonths());
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public boolean isBirthDateEstimated() {
        return birthDateEstimated;
    }

    public Sex getSex() {
        return sex;
    }

    public Boolean getPregnant() {
        return pregnant;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public String getMedicalHistory() {
        return medicalHistory;
    }

    public String getAllergies() {
        return allergies;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
