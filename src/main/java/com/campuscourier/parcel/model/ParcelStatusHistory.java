package com.campuscourier.parcel.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * One row per status change of a parcel: the immutable audit trail that
 * powers tracking ("where has my parcel been, and when?").
 *
 * - Many history rows belong to one parcel (@ManyToOne); the parcel does
 *   NOT hold a list back (unidirectional — avoids huge accidental loads
 *   and circular references, same rule as the rider link).
 * - changedAt is ALWAYS backend-generated in @PrePersist: clients can
 *   neither supply nor forge timestamps. No setter exists on purpose.
 */
@Entity
@Table(name = "parcel_status_history")
public class ParcelStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parcel_id", nullable = false)
    private Parcel parcel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DeliveryStatus status;

    @Column(name = "description")
    private String description;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    /** For Hibernate only. Do not use in application code. */
    protected ParcelStatusHistory() {
    }

    public ParcelStatusHistory(Parcel parcel, DeliveryStatus status, String description) {
        this.parcel = parcel;
        this.status = status;
        this.description = description;
    }

    /** Backend timestamp, assigned once just before the first INSERT. */
    @PrePersist
    void stampChangedAt() {
        if (changedAt == null) {
            changedAt = LocalDateTime.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Parcel getParcel() {
        return parcel;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}
